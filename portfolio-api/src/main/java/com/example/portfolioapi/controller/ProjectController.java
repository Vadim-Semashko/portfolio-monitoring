package com.example.portfolioapi.controller;

import com.example.portfolioapi.dto.common.PageResponse;
import com.example.portfolioapi.dto.project.ProjectResponse;
import com.example.portfolioapi.dto.project.TransferProjectRequest;
import com.example.portfolioapi.entity.ProjectStatus;
import com.example.portfolioapi.service.ProjectService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/projects")
@Validated
public class ProjectController {

    private final ProjectService projectService;

    public ProjectController(ProjectService projectService) {
        this.projectService = projectService;
    }

    @GetMapping
    public PageResponse<ProjectResponse> getProjects(
            @RequestParam(required = false) @Size(max = 100) String search,
            @RequestParam(required = false) @Positive Long portfolioId,
            @RequestParam(required = false) @Positive Long managerId,
            @RequestParam(required = false) ProjectStatus status,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(required = false) List<String> sort,
            Authentication authentication
    ) {
        return projectService.getProjects(
                authentication.getName(),
                search,
                portfolioId,
                managerId,
                status,
                page,
                size,
                sort
        );
    }

    @GetMapping("/{projectId}")
    public ProjectResponse getProject(
            @PathVariable @Positive Long projectId,
            Authentication authentication
    ) {
        return projectService.getProject(projectId, authentication.getName());
    }

    @PatchMapping("/{projectId}/portfolio")
    public ProjectResponse transferProject(
            @PathVariable @Positive Long projectId,
            @Valid @RequestBody TransferProjectRequest request,
            Authentication authentication
    ) {
        return projectService.transferProject(projectId, request, authentication.getName());
    }

    @PostMapping("/{projectId}/cancel")
    @ResponseStatus(HttpStatus.OK)
    public ProjectResponse cancelProject(
            @PathVariable @Positive Long projectId,
            Authentication authentication
    ) {
        return projectService.cancelProject(projectId, authentication.getName());
    }
}
