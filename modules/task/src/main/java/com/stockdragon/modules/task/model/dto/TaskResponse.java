package com.stockdragon.modules.task.model.dto;

import com.stockdragon.modules.task.model.persistence.Task;

public record TaskResponse(
        String key,
        String name,
        String description,
        boolean available,
        TaskExecutionResponse lastExecution
) {

    public static TaskResponse from(Task task, TaskExecutionResponse lastExecution) {
        return new TaskResponse(task.getKey(), task.getName(), task.getDescription(), task.isAvailable(), lastExecution);
    }
}
