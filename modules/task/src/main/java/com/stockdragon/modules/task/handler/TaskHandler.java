package com.stockdragon.modules.task.handler;

public interface TaskHandler {

    String getKey();

    String getName();

    String getDescription();

    void execute(TaskContext context) throws Exception;
}
