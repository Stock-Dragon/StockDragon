package com.stockdragon.modules.task.controller;

import com.stockdragon.modules.task.model.dto.TaskExecutionDetailsResponse;
import com.stockdragon.modules.task.service.TaskExecutionService;
import com.stockdragon.modules.task.service.TaskQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/task-executions")
@RequiredArgsConstructor
public class TaskExecutionController {

    private final TaskQueryService taskQueryService;
    private final TaskExecutionService taskExecutionService;

    @GetMapping("/{id}")
    public TaskExecutionDetailsResponse getExecution(@PathVariable UUID id) {
        return taskQueryService.getExecution(id);
    }

    @PostMapping("/{id}/cancel")
    public ResponseEntity<TaskExecutionDetailsResponse> cancel(@PathVariable UUID id) {
        taskExecutionService.requestCancellation(id);
        return ResponseEntity.accepted().body(taskQueryService.getExecution(id));
    }
}
