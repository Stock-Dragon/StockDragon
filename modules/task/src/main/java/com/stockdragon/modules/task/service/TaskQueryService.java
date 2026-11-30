package com.stockdragon.modules.task.service;

import com.stockdragon.modules.task.exception.TaskExecutionNotFoundException;
import com.stockdragon.modules.task.exception.TaskNotFoundException;
import com.stockdragon.modules.task.model.dto.TaskExecutionDetailsResponse;
import com.stockdragon.modules.task.model.dto.TaskExecutionResponse;
import com.stockdragon.modules.task.model.dto.TaskResponse;
import com.stockdragon.modules.task.model.persistence.Task;
import com.stockdragon.modules.task.repository.TaskExecutionRepository;
import com.stockdragon.modules.task.repository.TaskRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TaskQueryService {

    private static final int MAX_EXECUTIONS_LIMIT = 100;

    private final TaskRepository taskRepository;
    private final TaskExecutionRepository taskExecutionRepository;

    public List<TaskResponse> getTasks() {
        return taskRepository.findAllByOrderByNameAsc().stream()
                .map(this::toResponse)
                .toList();
    }

    public TaskResponse getTask(String taskKey) {
        return toResponse(loadTask(taskKey));
    }

    public List<TaskExecutionResponse> getExecutions(String taskKey, int limit) {
        Limit clamped = Limit.of(Math.clamp(limit, 1, MAX_EXECUTIONS_LIMIT));
        return taskExecutionRepository.findByTaskOrderByCreatedAtDesc(loadTask(taskKey), clamped).stream()
                .map(TaskExecutionResponse::from)
                .toList();
    }

    public TaskExecutionDetailsResponse getExecution(UUID executionId) {
        return taskExecutionRepository.findById(executionId)
                .map(TaskExecutionDetailsResponse::from)
                .orElseThrow(() -> new TaskExecutionNotFoundException(executionId));
    }

    private TaskResponse toResponse(Task task) {
        TaskExecutionResponse lastExecution = taskExecutionRepository.findFirstByTaskOrderByCreatedAtDesc(task)
                .map(TaskExecutionResponse::from)
                .orElse(null);
        return TaskResponse.from(task, lastExecution);
    }

    private Task loadTask(String taskKey) {
        return taskRepository.findByKey(taskKey).orElseThrow(() -> new TaskNotFoundException(taskKey));
    }
}
