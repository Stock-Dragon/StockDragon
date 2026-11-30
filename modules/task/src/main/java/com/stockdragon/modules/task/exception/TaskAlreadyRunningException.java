package com.stockdragon.modules.task.exception;

public class TaskAlreadyRunningException extends RuntimeException {

    private static final String MESSAGE = "Task %s is already running";

    public TaskAlreadyRunningException(String key) {
        super(MESSAGE.formatted(key));
    }
}
