package com.stockdragon.modules.task.exception;

import java.util.UUID;

public class TaskExecutionNotFoundException extends RuntimeException {

    private static final String MESSAGE = "Task execution %s not found";

    public TaskExecutionNotFoundException(UUID id) {
        super(MESSAGE.formatted(id));
    }
}
