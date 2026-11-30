package com.example.portfolioapi.controller;

import com.example.portfolioapi.dto.common.PageResponse;
import com.example.portfolioapi.dto.progress.SaveTaskProgressRequest;
import com.example.portfolioapi.dto.progress.TaskProgressResponse;
import com.example.portfolioapi.service.TaskProgressService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@Validated
@RequestMapping("/api/tasks/{taskId}/progress")
public class TaskProgressController {
    private final TaskProgressService progressService;

    public TaskProgressController(TaskProgressService progressService) {
        this.progressService = progressService;
    }

    @PutMapping
    public TaskProgressResponse saveProgress(
            @PathVariable @Positive Long taskId,
            @Valid @RequestBody SaveTaskProgressRequest request,
            Authentication authentication
    ) {
        return progressService.saveProgress(taskId, request, authentication.getName());
    }

    @GetMapping
    public PageResponse<TaskProgressResponse> getHistory(
            @PathVariable @Positive Long taskId,
            @RequestParam(required = false) LocalDate fromDate,
            @RequestParam(required = false) LocalDate toDate,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(required = false) List<String> sort,
            Authentication authentication
    ) {
        return progressService.getProgressHistory(
                taskId, authentication.getName(), fromDate, toDate, page, size, sort
        );
    }
}
