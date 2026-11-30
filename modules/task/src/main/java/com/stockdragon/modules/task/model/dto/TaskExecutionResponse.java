package com.stockdragon.modules.task.model.dto;

import com.stockdragon.modules.task.model.persistence.TaskExecution;
import com.stockdragon.modules.task.model.type.TaskExecutionStatus;

import java.time.LocalDateTime;

public record TaskExecutionResponse(
        String executionId,
        String taskKey,
        TaskExecutionStatus status,
        String triggeredBy,
        LocalDateTime createdAt,
        LocalDateTime startedAt,
        LocalDateTime finishedAt,
        Integer progressDone,
        Integer progressTotal,
        boolean cancellationRequested,
        String errorMessage
) {

    public static TaskExecutionResponse from(TaskExecution execution) {
        return new TaskExecutionResponse(
                execution.getId().toString(),
                execution.getTask().getKey(),
                execution.getStatus(),
                execution.getTriggeredBy() == null ? null : execution.getTriggeredBy().getEmail(),
                execution.getCreatedAt(),
                execution.getStartedAt(),
                execution.getFinishedAt(),
                execution.getProgressDone(),
                execution.getProgressTotal(),
                execution.isCancellationRequested(),
                execution.getErrorMessage()
        );
    }
}
