package com.stockdragon.modules.task.controller;

import com.stockdragon.modules.auth.security.UserPrincipal;
import com.stockdragon.modules.task.model.dto.TaskExecutionDetailsResponse;
import com.stockdragon.modules.task.model.dto.TaskExecutionResponse;
import com.stockdragon.modules.task.model.dto.TaskResponse;
import com.stockdragon.modules.task.service.TaskQueryService;
import com.stockdragon.modules.task.service.TaskRunner;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/tasks")
@RequiredArgsConstructor
public class TaskController {

    private final TaskQueryService taskQueryService;
    private final TaskRunner taskRunner;

    @GetMapping
    public List<TaskResponse> getTasks() {
        return taskQueryService.getTasks();
    }

    @GetMapping("/{key}")
    public TaskResponse getTask(@PathVariable String key) {
        return taskQueryService.getTask(key);
    }

    @GetMapping("/{key}/executions")
    public List<TaskExecutionResponse> getExecutions(@PathVariable String key,
                                                     @RequestParam(defaultValue = "20") int limit) {
        return taskQueryService.getExecutions(key, limit);
    }

    @PostMapping("/{key}/executions")
    public ResponseEntity<TaskExecutionDetailsResponse> start(@PathVariable String key,
                                                              @AuthenticationPrincipal UserPrincipal principal) {
        UUID executionId = taskRunner.start(key, principal.getUserId());
        return ResponseEntity.accepted().body(taskQueryService.getExecution(executionId));
    }
}
