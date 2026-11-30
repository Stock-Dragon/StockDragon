package com.stockdragon.modules.task.service;

import com.stockdragon.modules.task.handler.TaskHandler;
import com.stockdragon.modules.task.model.persistence.Task;
import com.stockdragon.modules.task.repository.TaskRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class TaskSynchronizationService {

    private static final String INFO_SYNCHRONIZED = "Registered {} tasks, {} tasks no longer available";

    private final TaskRepository taskRepository;

    @Transactional
    public void synchronize(Collection<TaskHandler> handlers) {
        Map<String, Task> stored = taskRepository.findAll().stream()
                .collect(Collectors.toMap(Task::getKey, Function.identity()));
        for (TaskHandler handler : handlers) {
            Task task = stored.remove(handler.getKey());
            if (task == null) {
                task = new Task();
                task.setKey(handler.getKey());
            }
            task.setName(handler.getName());
            task.setDescription(handler.getDescription());
            task.setAvailable(true);
            taskRepository.save(task);
        }
        stored.values().forEach(task -> task.setAvailable(false));
        log.info(INFO_SYNCHRONIZED, handlers.size(), stored.size());
    }
}
