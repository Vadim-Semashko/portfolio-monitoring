package com.example.portfolioapi.controller;

import com.example.portfolioapi.dto.common.PageResponse;
import com.example.portfolioapi.dto.portfolio.CreatePortfolioRequest;
import com.example.portfolioapi.dto.portfolio.PortfolioResponse;
import com.example.portfolioapi.dto.project.CreateProjectRequest;
import com.example.portfolioapi.dto.project.ProjectResponse;
import com.example.portfolioapi.entity.ProjectStatus;
import com.example.portfolioapi.service.PortfolioService;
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
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/portfolios")
@Validated
public class PortfolioController {

    private final PortfolioService portfolioService;
    private final ProjectService projectService;

    public PortfolioController(PortfolioService portfolioService, ProjectService projectService) {
        this.portfolioService = portfolioService;
        this.projectService = projectService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PortfolioResponse createPortfolio(
            @Valid @RequestBody CreatePortfolioRequest request,
            Authentication authentication
    ) {
        return portfolioService.createPortfolio(request, authentication.getName());
    }

    @PostMapping("/{portfolioId}/projects")
    @ResponseStatus(HttpStatus.CREATED)
    public ProjectResponse createProject(
            @PathVariable @Positive Long portfolioId,
            @Valid @RequestBody CreateProjectRequest request,
            Authentication authentication
    ) {
        return projectService.createProject(portfolioId, request, authentication.getName());
    }

    @GetMapping
    public PageResponse<PortfolioResponse> getPortfolios(
            @RequestParam(required = false) @Size(max = 100) String search,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(required = false) List<String> sort,
            Authentication authentication
    ) {
        return portfolioService.getPortfolios(
                authentication.getName(), search, page, size, sort
        );
    }

    @GetMapping("/{portfolioId}")
    public PortfolioResponse getPortfolio(
            @PathVariable @Positive Long portfolioId,
            Authentication authentication
    ) {
        return portfolioService.getPortfolio(portfolioId, authentication.getName());
    }

    @GetMapping("/{portfolioId}/projects")
    public PageResponse<ProjectResponse> getPortfolioProjects(
            @PathVariable @Positive Long portfolioId,
            @RequestParam(required = false) @Size(max = 100) String search,
            @RequestParam(required = false) @Positive Long managerId,
            @RequestParam(required = false) ProjectStatus status,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(required = false) List<String> sort,
            Authentication authentication
    ) {
        return projectService.getProjectsByPortfolio(
                portfolioId,
                authentication.getName(),
                search,
                managerId,
                status,
                page,
                size,
                sort
        );
    }
}
