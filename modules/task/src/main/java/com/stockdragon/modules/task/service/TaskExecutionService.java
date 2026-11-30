package com.stockdragon.modules.task.service;

import com.stockdragon.modules.auth.model.persistence.User;
import com.stockdragon.modules.auth.repository.UserRepository;
import com.stockdragon.modules.task.exception.TaskAlreadyRunningException;
import com.stockdragon.modules.task.exception.TaskExecutionNotActiveException;
import com.stockdragon.modules.task.exception.TaskExecutionNotFoundException;
import com.stockdragon.modules.task.exception.TaskNotFoundException;
import com.stockdragon.modules.task.model.persistence.Task;
import com.stockdragon.modules.task.model.persistence.TaskExecution;
import com.stockdragon.modules.task.model.type.TaskExecutionStatus;
import com.stockdragon.modules.task.repository.TaskExecutionRepository;
import com.stockdragon.modules.task.repository.TaskRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TaskExecutionService {

    private static final String LOG_LINE = "[%s] %s\n";

    private final TaskRepository taskRepository;
    private final TaskExecutionRepository taskExecutionRepository;
    private final UserRepository userRepository;

    @Transactional
    public UUID create(String taskKey, String triggeredByEmail) {
        Task task = taskRepository.findByKey(taskKey)
                .filter(Task::isAvailable)
                .orElseThrow(() -> new TaskNotFoundException(taskKey));
        if (taskExecutionRepository.existsByTaskAndStatusIn(task, TaskExecutionStatus.ACTIVE)) {
            throw new TaskAlreadyRunningException(taskKey);
        }
        User triggeredBy = triggeredByEmail == null ? null : userRepository.findByEmail(triggeredByEmail).orElse(null);
        try {
            return taskExecutionRepository.saveAndFlush(new TaskExecution(task, triggeredBy)).getId();
        } catch (DataIntegrityViolationException e) {
            throw new TaskAlreadyRunningException(taskKey);
        }
    }

    @Transactional
    public boolean markRunning(UUID executionId) {
        TaskExecution execution = load(executionId);
        LocalDateTime now = LocalDateTime.now();
        if (execution.isCancellationRequested()) {
            execution.setStatus(TaskExecutionStatus.CANCELLED);
            execution.setFinishedAt(now);
            return false;
        }
        execution.setStatus(TaskExecutionStatus.RUNNING);
        execution.setStartedAt(now);
        return true;
    }

    @Transactional
    public TaskExecutionStatus markFinished(UUID executionId) {
        TaskExecution execution = load(executionId);
        execution.setStatus(execution.isCancellationRequested()
                ? TaskExecutionStatus.CANCELLED
                : TaskExecutionStatus.SUCCEEDED);
        execution.setFinishedAt(LocalDateTime.now());
        return execution.getStatus();
    }

    @Transactional
    public void markFailed(UUID executionId, String errorMessage) {
        TaskExecution execution = load(executionId);
        execution.setStatus(TaskExecutionStatus.FAILED);
        execution.setErrorMessage(errorMessage);
        execution.setFinishedAt(LocalDateTime.now());
    }

    @Transactional
    public void requestCancellation(UUID executionId) {
        TaskExecution execution = load(executionId);
        if (!execution.getStatus().isActive()) {
            throw new TaskExecutionNotActiveException(executionId);
        }
        execution.setCancellationRequested(true);
    }

    @Transactional
    public void reportProgress(UUID executionId, int done, int total) {
        taskExecutionRepository.updateProgress(executionId, done, total, LocalDateTime.now());
    }

    @Transactional
    public void appendLog(UUID executionId, String message) {
        String time = LocalTime.now().truncatedTo(ChronoUnit.SECONDS).format(DateTimeFormatter.ISO_LOCAL_TIME);
        taskExecutionRepository.appendLog(executionId, LOG_LINE.formatted(time, message), LocalDateTime.now());
    }

    @Transactional(readOnly = true)
    public boolean isCancellationRequested(UUID executionId) {
        return taskExecutionRepository.findCancellationRequestedById(executionId)
                .orElseThrow(() -> new TaskExecutionNotFoundException(executionId));
    }

    @Transactional
    public int interruptActive() {
        return taskExecutionRepository.updateStatusWhereStatusIn(
                TaskExecutionStatus.ACTIVE, TaskExecutionStatus.INTERRUPTED, LocalDateTime.now());
    }

    private TaskExecution load(UUID executionId) {
        return taskExecutionRepository.findById(executionId)
                .orElseThrow(() -> new TaskExecutionNotFoundException(executionId));
    }
}
