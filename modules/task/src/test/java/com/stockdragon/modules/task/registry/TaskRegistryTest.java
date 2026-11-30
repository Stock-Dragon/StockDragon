package com.stockdragon.modules.task.registry;

import com.stockdragon.modules.task.handler.TaskContext;
import com.stockdragon.modules.task.handler.TaskHandler;
import com.stockdragon.modules.task.service.TaskExecutionService;
import com.stockdragon.modules.task.service.TaskSynchronizationService;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class TaskRegistryTest {

    private final TaskSynchronizationService synchronizationService = mock(TaskSynchronizationService.class);
    private final TaskExecutionService executionService = mock(TaskExecutionService.class);

    @Test
    void findsHandlerByKey() {
        TaskHandler first = handler("first");
        TaskHandler second = handler("second");

        TaskRegistry registry = registry(List.of(first, second));

        assertThat(registry.find("second")).containsSame(second);
        assertThat(registry.find("unknown")).isEmpty();
        assertThat(registry.getHandlers()).containsExactly(first, second);
    }

    @Test
    void rejectsDuplicatedKeys() {
        assertThatThrownBy(() -> registry(List.of(handler("same"), handler("same"))))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("same");
    }

    @Test
    void rejectsBlankKey() {
        assertThatThrownBy(() -> registry(List.of(handler(" "))))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void synchronizesTasksAndInterruptsUnfinishedExecutionsOnStartup() {
        TaskHandler handler = handler("first");
        TaskRegistry registry = registry(List.of(handler));

        registry.afterSingletonsInstantiated();

        verify(synchronizationService).synchronize(argThat(handlers -> handlers.size() == 1 && handlers.contains(handler)));
        verify(executionService).interruptActive();
    }

    private TaskRegistry registry(List<TaskHandler> handlers) {
        return new TaskRegistry(handlers, synchronizationService, executionService);
    }

    private TaskHandler handler(String key) {
        return new TaskHandler() {
            @Override public String getKey() { return key; }
            @Override public String getName() { return key; }
            @Override public String getDescription() { return key; }
            @Override public void execute(TaskContext context) { }
        };
    }
}
