package com.stockdragon.modules.task.registry;

import com.stockdragon.modules.task.handler.TaskHandler;
import com.stockdragon.modules.task.service.TaskExecutionService;
import com.stockdragon.modules.task.service.TaskSynchronizationService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Slf4j
@Component
public class TaskRegistry implements SmartInitializingSingleton {

    private static final String ERROR_BLANK_KEY = "Task handler %s has a blank key";
    private static final String ERROR_DUPLICATED_KEY = "Task key %s is used by both %s and %s";
    private static final String WARN_INTERRUPTED = "Marked {} unfinished task executions as interrupted";

    private final Map<String, TaskHandler> handlers;
    private final TaskSynchronizationService taskSynchronizationService;
    private final TaskExecutionService taskExecutionService;

    public TaskRegistry(List<TaskHandler> handlers,
                        TaskSynchronizationService taskSynchronizationService,
                        TaskExecutionService taskExecutionService) {
        this.handlers = index(handlers);
        this.taskSynchronizationService = taskSynchronizationService;
        this.taskExecutionService = taskExecutionService;
    }

    @Override
    public void afterSingletonsInstantiated() {
        taskSynchronizationService.synchronize(handlers.values());
        int interrupted = taskExecutionService.interruptActive();
        if (interrupted > 0) {
            log.warn(WARN_INTERRUPTED, interrupted);
        }
    }

    public Optional<TaskHandler> find(String key) {
        return Optional.ofNullable(handlers.get(key));
    }

    public Collection<TaskHandler> getHandlers() {
        return Collections.unmodifiableCollection(handlers.values());
    }

    private static Map<String, TaskHandler> index(List<TaskHandler> handlers) {
        Map<String, TaskHandler> byKey = new LinkedHashMap<>();
        for (TaskHandler handler : handlers) {
            String key = handler.getKey();
            if (key == null || key.isBlank()) {
                throw new IllegalStateException(ERROR_BLANK_KEY.formatted(handler.getClass().getName()));
            }
            TaskHandler previous = byKey.putIfAbsent(key, handler);
            if (previous != null) {
                throw new IllegalStateException(ERROR_DUPLICATED_KEY.formatted(
                        key, previous.getClass().getName(), handler.getClass().getName()));
            }
        }
        return byKey;
    }
}
