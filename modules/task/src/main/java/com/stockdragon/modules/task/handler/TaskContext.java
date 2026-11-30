package com.stockdragon.modules.task.handler;

import java.util.UUID;

public interface TaskContext {

    UUID getExecutionId();

    void reportProgress(int done, int total);

    void log(String message);

    boolean isCancellationRequested();
}
