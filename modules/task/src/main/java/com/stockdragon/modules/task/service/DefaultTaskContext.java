package com.stockdragon.modules.task.service;

import com.stockdragon.modules.task.handler.TaskContext;
import lombok.RequiredArgsConstructor;

import java.util.UUID;

@RequiredArgsConstructor
class DefaultTaskContext implements TaskContext {

    private static final String ERROR_INVALID_PROGRESS = "Invalid progress %d of %d";

    private final UUID executionId;
    private final TaskExecutionService taskExecutionService;

    @Override
    public UUID getExecutionId() {
        return executionId;
    }

    @Override
    public void reportProgress(int done, int total) {
        if (done < 0 || total < 0 || done > total) {
            throw new IllegalArgumentException(ERROR_INVALID_PROGRESS.formatted(done, total));
        }
        taskExecutionService.reportProgress(executionId, done, total);
    }

    @Override
    public void log(String message) {
        taskExecutionService.appendLog(executionId, message);
    }

    @Override
    public boolean isCancellationRequested() {
        return taskExecutionService.isCancellationRequested(executionId);
    }
}
