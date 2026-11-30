package com.stockdragon.modules.task.service;

import com.stockdragon.modules.task.exception.TaskNotFoundException;
import com.stockdragon.modules.task.handler.TaskHandler;
import com.stockdragon.modules.task.model.type.TaskExecutionStatus;
import com.stockdragon.modules.task.registry.TaskRegistry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.UUID;
import java.util.concurrent.Executor;
import java.util.concurrent.RejectedExecutionException;

@Slf4j
@Service
@RequiredArgsConstructor
public class TaskRunner {

    private static final String INFO_STARTED = "Task {} started (execution {})";
    private static final String INFO_FINISHED = "Task {} finished with status {} (execution {})";
    private static final String INFO_CANCELLED_BEFORE_START = "Task {} cancelled before start (execution {})";
    private static final String WARN_FAILED = "Task {} failed (execution {})";
    private static final String ERROR_RESULT_NOT_STORED = "Cannot store the failure of execution {}";

    private final TaskRegistry taskRegistry;
    private final TaskExecutionService taskExecutionService;
    private final Executor taskRunnerExecutor;

    public UUID start(String taskKey, UUID triggeredByUserId) {
        TaskHandler handler = taskRegistry.find(taskKey).orElseThrow(() -> new TaskNotFoundException(taskKey));
        UUID executionId = taskExecutionService.create(taskKey, triggeredByUserId);
        try {
            taskRunnerExecutor.execute(() -> run(handler, executionId));
        } catch (RejectedExecutionException e) {
            taskExecutionService.markFailed(executionId, describe(e));
            throw e;
        }
        return executionId;
    }

    private void run(TaskHandler handler, UUID executionId) {
        try {
            if (!taskExecutionService.markRunning(executionId)) {
                log.info(INFO_CANCELLED_BEFORE_START, handler.getKey(), executionId);
                return;
            }
            log.info(INFO_STARTED, handler.getKey(), executionId);
            handler.execute(new DefaultTaskContext(executionId, taskExecutionService));
            TaskExecutionStatus status = taskExecutionService.markFinished(executionId);
            log.info(INFO_FINISHED, handler.getKey(), status, executionId);
        } catch (Exception e) {
            if (e instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            log.warn(WARN_FAILED, handler.getKey(), executionId, e);
            markFailed(executionId, e);
        }
    }

    private void markFailed(UUID executionId, Exception cause) {
        try {
            taskExecutionService.markFailed(executionId, describe(cause));
        } catch (RuntimeException e) {
            log.error(ERROR_RESULT_NOT_STORED, executionId, e);
        }
    }

    private String describe(Exception e) {
        return e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
    }
}
