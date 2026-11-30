package com.stockdragon.modules.task.model.dto;

import com.stockdragon.modules.task.model.persistence.TaskExecution;

public record TaskExecutionDetailsResponse(
        TaskExecutionResponse execution,
        String log
) {

    public static TaskExecutionDetailsResponse from(TaskExecution execution) {
        return new TaskExecutionDetailsResponse(TaskExecutionResponse.from(execution), execution.getLog());
    }
}
