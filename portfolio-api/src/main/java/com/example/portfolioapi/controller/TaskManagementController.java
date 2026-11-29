package com.example.portfolioapi.controller;

import com.example.portfolioapi.dto.task.TaskResponse;
import com.example.portfolioapi.dto.task.UpdateTaskRequest;
import com.example.portfolioapi.service.TaskService;

import jakarta.validation.Valid;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/tasks/{taskId}")
public class TaskManagementController {

    private final TaskService taskService;

    public TaskManagementController(TaskService taskService) {
        this.taskService = taskService;
    }

    @PutMapping
    public TaskResponse updateTask(
            @PathVariable Long taskId,
            @Valid @RequestBody UpdateTaskRequest request,
            Authentication authentication
    ) {
        return taskService.updateTask(taskId, request, authentication.getName());
    }
}
