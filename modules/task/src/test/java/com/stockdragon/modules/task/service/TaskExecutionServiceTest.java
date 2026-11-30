package com.stockdragon.modules.task.service;

import com.stockdragon.modules.auth.repository.UserRepository;
import com.stockdragon.modules.task.exception.TaskAlreadyRunningException;
import com.stockdragon.modules.task.exception.TaskExecutionNotActiveException;
import com.stockdragon.modules.task.exception.TaskNotFoundException;
import com.stockdragon.modules.task.model.persistence.Task;
import com.stockdragon.modules.task.model.persistence.TaskExecution;
import com.stockdragon.modules.task.model.type.TaskExecutionStatus;
import com.stockdragon.modules.task.repository.TaskExecutionRepository;
import com.stockdragon.modules.task.repository.TaskRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TaskExecutionServiceTest {

    private static final String KEY = "test-task";
    private static final UUID EXECUTION_ID = UUID.randomUUID();

    @Mock
    private TaskRepository taskRepository;
    @Mock
    private TaskExecutionRepository taskExecutionRepository;
    @Mock
    private UserRepository userRepository;

    private TaskExecutionService service;
    private final Task task = new Task(KEY, "Test", null, true);

    @BeforeEach
    void setUp() {
        service = new TaskExecutionService(taskRepository, taskExecutionRepository, userRepository);
    }

    @Test
    void rejectsUnknownTask() {
        when(taskRepository.findByKey(KEY)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.create(KEY, null)).isInstanceOf(TaskNotFoundException.class);
    }

    @Test
    void rejectsUnavailableTask() {
        when(taskRepository.findByKey(KEY)).thenReturn(Optional.of(new Task(KEY, "Test", null, false)));

        assertThatThrownBy(() -> service.create(KEY, null)).isInstanceOf(TaskNotFoundException.class);
    }

    @Test
    void rejectsTaskThatIsAlreadyRunning() {
        when(taskRepository.findByKey(KEY)).thenReturn(Optional.of(task));
        when(taskExecutionRepository.existsByTaskAndStatusIn(task, TaskExecutionStatus.ACTIVE)).thenReturn(true);

        assertThatThrownBy(() -> service.create(KEY, null)).isInstanceOf(TaskAlreadyRunningException.class);
        verify(taskExecutionRepository, never()).saveAndFlush(any());
    }

    @Test
    void translatesActiveExecutionConstraintViolation() {
        when(taskRepository.findByKey(KEY)).thenReturn(Optional.of(task));
        when(taskExecutionRepository.saveAndFlush(any())).thenThrow(new DataIntegrityViolationException("duplicate"));

        assertThatThrownBy(() -> service.create(KEY, null)).isInstanceOf(TaskAlreadyRunningException.class);
    }

    @Test
    void markRunningCancelsExecutionRequestedToCancelBeforeStart() {
        TaskExecution execution = execution(TaskExecutionStatus.PENDING);
        execution.setCancellationRequested(true);

        assertThat(service.markRunning(EXECUTION_ID)).isFalse();
        assertThat(execution.getStatus()).isEqualTo(TaskExecutionStatus.CANCELLED);
        assertThat(execution.getFinishedAt()).isNotNull();
        assertThat(execution.getStartedAt()).isNull();
    }

    @Test
    void markRunningStartsExecution() {
        TaskExecution execution = execution(TaskExecutionStatus.PENDING);

        assertThat(service.markRunning(EXECUTION_ID)).isTrue();
        assertThat(execution.getStatus()).isEqualTo(TaskExecutionStatus.RUNNING);
        assertThat(execution.getStartedAt()).isNotNull();
    }

    @Test
    void markFinishedUsesCancelledStatusWhenCancellationWasRequested() {
        TaskExecution execution = execution(TaskExecutionStatus.RUNNING);
        execution.setCancellationRequested(true);

        assertThat(service.markFinished(EXECUTION_ID)).isEqualTo(TaskExecutionStatus.CANCELLED);
    }

    @Test
    void markFinishedSucceedsWithoutCancellation() {
        execution(TaskExecutionStatus.RUNNING);

        assertThat(service.markFinished(EXECUTION_ID)).isEqualTo(TaskExecutionStatus.SUCCEEDED);
    }

    @Test
    void markFailedStoresErrorMessage() {
        TaskExecution execution = execution(TaskExecutionStatus.RUNNING);

        service.markFailed(EXECUTION_ID, "boom");

        assertThat(execution.getStatus()).isEqualTo(TaskExecutionStatus.FAILED);
        assertThat(execution.getErrorMessage()).isEqualTo("boom");
        assertThat(execution.getFinishedAt()).isNotNull();
    }

    @Test
    void requestCancellationRejectsFinishedExecution() {
        execution(TaskExecutionStatus.SUCCEEDED);

        assertThatThrownBy(() -> service.requestCancellation(EXECUTION_ID))
                .isInstanceOf(TaskExecutionNotActiveException.class);
    }

    @Test
    void requestCancellationFlagsActiveExecution() {
        TaskExecution execution = execution(TaskExecutionStatus.RUNNING);

        service.requestCancellation(EXECUTION_ID);

        assertThat(execution.isCancellationRequested()).isTrue();
    }

    private TaskExecution execution(TaskExecutionStatus status) {
        TaskExecution execution = new TaskExecution(task, null);
        execution.setStatus(status);
        when(taskExecutionRepository.findById(EXECUTION_ID)).thenReturn(Optional.of(execution));
        return execution;
    }
}
