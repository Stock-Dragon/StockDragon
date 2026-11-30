package com.stockdragon.modules.task.service;

import com.stockdragon.modules.task.exception.TaskNotFoundException;
import com.stockdragon.modules.task.handler.TaskContext;
import com.stockdragon.modules.task.handler.TaskHandler;
import com.stockdragon.modules.task.model.type.TaskExecutionStatus;
import com.stockdragon.modules.task.registry.TaskRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.Executor;
import java.util.concurrent.RejectedExecutionException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TaskRunnerTest {

    private static final String KEY = "test-task";
    private static final UUID USER_ID = UUID.randomUUID();
    private static final UUID EXECUTION_ID = UUID.randomUUID();

    @Mock
    private TaskRegistry taskRegistry;
    @Mock
    private TaskExecutionService taskExecutionService;
    @Mock
    private TaskHandler handler;

    private TaskRunner runner;

    @BeforeEach
    void setUp() {
        Executor directExecutor = Runnable::run;
        runner = new TaskRunner(taskRegistry, taskExecutionService, directExecutor);
    }

    @Test
    void runsHandlerAndMarksExecutionFinished() throws Exception {
        givenStartableTask();
        when(taskExecutionService.markRunning(EXECUTION_ID)).thenReturn(true);
        when(taskExecutionService.markFinished(EXECUTION_ID)).thenReturn(TaskExecutionStatus.SUCCEEDED);

        UUID executionId = runner.start(KEY, USER_ID);

        assertThat(executionId).isEqualTo(EXECUTION_ID);
        verify(handler).execute(any(TaskContext.class));
        verify(taskExecutionService).markFinished(EXECUTION_ID);
        verify(taskExecutionService, never()).markFailed(any(), any());
    }

    @Test
    void marksExecutionFailedWhenHandlerThrows() throws Exception {
        givenStartableTask();
        when(taskExecutionService.markRunning(EXECUTION_ID)).thenReturn(true);
        doThrow(new IllegalStateException("XTB is down")).when(handler).execute(any());

        runner.start(KEY, USER_ID);

        verify(taskExecutionService).markFailed(EXECUTION_ID, "XTB is down");
        verify(taskExecutionService, never()).markFinished(any());
    }

    @Test
    void usesExceptionClassWhenMessageIsMissing() throws Exception {
        givenStartableTask();
        when(taskExecutionService.markRunning(EXECUTION_ID)).thenReturn(true);
        doThrow(new NullPointerException()).when(handler).execute(any());

        runner.start(KEY, USER_ID);

        verify(taskExecutionService).markFailed(EXECUTION_ID, "NullPointerException");
    }

    @Test
    void skipsHandlerWhenCancelledBeforeStart() throws Exception {
        givenStartableTask();
        when(taskExecutionService.markRunning(EXECUTION_ID)).thenReturn(false);

        runner.start(KEY, USER_ID);

        verify(handler, never()).execute(any());
        verify(taskExecutionService, never()).markFinished(any());
    }

    @Test
    void throwsForUnknownTask() {
        when(taskRegistry.find(KEY)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> runner.start(KEY, USER_ID)).isInstanceOf(TaskNotFoundException.class);
        verifyNoInteractions(taskExecutionService);
    }

    @Test
    void marksExecutionFailedWhenExecutorRejectsIt() {
        givenStartableTask();
        Executor rejecting = command -> {
            throw new RejectedExecutionException("shutting down");
        };
        runner = new TaskRunner(taskRegistry, taskExecutionService, rejecting);

        assertThatThrownBy(() -> runner.start(KEY, USER_ID)).isInstanceOf(RejectedExecutionException.class);
        verify(taskExecutionService).markFailed(EXECUTION_ID, "shutting down");
    }

    private void givenStartableTask() {
        when(taskRegistry.find(KEY)).thenReturn(Optional.of(handler));
        when(taskExecutionService.create(KEY, USER_ID)).thenReturn(EXECUTION_ID);
    }
}
