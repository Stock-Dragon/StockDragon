package com.stockdragon.modules.task.service;

import com.stockdragon.modules.task.handler.TaskContext;
import com.stockdragon.modules.task.handler.TaskHandler;
import com.stockdragon.modules.task.model.persistence.Task;
import com.stockdragon.modules.task.repository.TaskRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TaskSynchronizationServiceTest {

    private final TaskRepository taskRepository = mock(TaskRepository.class);
    private final TaskSynchronizationService service = new TaskSynchronizationService(taskRepository);

    @Test
    void createsNewUpdatesExistingAndDisablesRemovedTasks() {
        Task existing = new Task("existing", "Old name", "Old description", false);
        Task removed = new Task("removed", "Removed", null, true);
        when(taskRepository.findAll()).thenReturn(List.of(existing, removed));

        service.synchronize(List.of(handler("existing", "New name"), handler("new", "New task")));

        ArgumentCaptor<Task> saved = ArgumentCaptor.forClass(Task.class);
        verify(taskRepository, times(2)).save(saved.capture());
        assertThat(saved.getAllValues())
                .extracting(Task::getKey, Task::getName, Task::isAvailable)
                .containsExactly(
                        tuple("existing", "New name", true),
                        tuple("new", "New task", true));
        assertThat(saved.getAllValues().getFirst()).isSameAs(existing);
        assertThat(removed.isAvailable()).isFalse();
    }

    private TaskHandler handler(String key, String name) {
        return new TaskHandler() {
            @Override public String getKey() { return key; }
            @Override public String getName() { return name; }
            @Override public String getDescription() { return name + " description"; }
            @Override public void execute(TaskContext context) { }
        };
    }
}
