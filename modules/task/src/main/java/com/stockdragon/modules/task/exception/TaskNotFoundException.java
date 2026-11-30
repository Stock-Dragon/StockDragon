package com.stockdragon.modules.task.exception;

public class TaskNotFoundException extends RuntimeException {

    private static final String MESSAGE = "Task %s not found";

    public TaskNotFoundException(String key) {
        super(MESSAGE.formatted(key));
    }
}
