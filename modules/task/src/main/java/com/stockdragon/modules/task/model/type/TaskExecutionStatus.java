package com.stockdragon.modules.task.model.type;

import java.util.Set;

public enum TaskExecutionStatus {
    PENDING,
    RUNNING,
    SUCCEEDED,
    FAILED,
    CANCELLED,
    INTERRUPTED;

    public static final Set<TaskExecutionStatus> ACTIVE = Set.of(PENDING, RUNNING);

    public boolean isActive() {
        return ACTIVE.contains(this);
    }
}
