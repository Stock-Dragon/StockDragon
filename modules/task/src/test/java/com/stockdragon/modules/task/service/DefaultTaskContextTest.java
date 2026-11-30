package com.stockdragon.modules.task.service;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class DefaultTaskContextTest {

    private static final UUID EXECUTION_ID = UUID.randomUUID();

    private final TaskExecutionService taskExecutionService = mock(TaskExecutionService.class);
    private final DefaultTaskContext context = new DefaultTaskContext(EXECUTION_ID, taskExecutionService);

    @Test
    void delegatesToExecutionService() {
        when(taskExecutionService.isCancellationRequested(EXECUTION_ID)).thenReturn(true);

        context.reportProgress(5, 10);
        context.log("hello");

        assertThat(context.isCancellationRequested()).isTrue();
        assertThat(context.getExecutionId()).isEqualTo(EXECUTION_ID);
        verify(taskExecutionService).reportProgress(EXECUTION_ID, 5, 10);
        verify(taskExecutionService).appendLog(EXECUTION_ID, "hello");
    }

    @Test
    void rejectsProgressAboveTotal() {
        assertThatThrownBy(() -> context.reportProgress(11, 10)).isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(taskExecutionService);
    }

    @Test
    void rejectsNegativeProgress() {
        assertThatThrownBy(() -> context.reportProgress(-1, 10)).isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(taskExecutionService);
    }
}
