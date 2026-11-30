package com.stockdragon.modules.task.exception;

import java.util.UUID;

public class TaskExecutionNotActiveException extends RuntimeException {

    private static final String MESSAGE = "Task execution %s is not running";

    public TaskExecutionNotActiveException(UUID id) {
        super(MESSAGE.formatted(id));
    }
}
