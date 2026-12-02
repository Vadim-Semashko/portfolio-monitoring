package com.example.portfolioui.client;

import com.example.portfolioui.client.query.ApiQuery;
import com.example.portfolioui.client.query.PageQuery;
import com.example.portfolioui.dto.common.PageResponse;
import com.example.portfolioui.dto.project.CreateProjectRequest;
import com.example.portfolioui.dto.project.ProjectManagerOptionResponse;
import com.example.portfolioui.dto.project.ProjectResponse;
import com.example.portfolioui.dto.project.ProjectStatus;
import com.example.portfolioui.dto.project.TransferProjectRequest;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class ProjectApiClient {
    private static final ParameterizedTypeReference<PageResponse<ProjectResponse>> PAGE = new ParameterizedTypeReference<>() {};
    private static final ParameterizedTypeReference<List<ProjectManagerOptionResponse>> MANAGERS = new ParameterizedTypeReference<>() {};
    private final ApiRequest api;

    public ProjectApiClient(ApiRequest api) { this.api = api; }

    public PageResponse<ProjectResponse> find(String search, Long portfolioId, Long managerId,
                                              ProjectStatus status, PageQuery page) {
        return api.get("/api/projects", PAGE, uri -> {
            ApiQuery.add(uri, "search", search);
            ApiQuery.add(uri, "portfolioId", portfolioId);
            ApiQuery.add(uri, "managerId", managerId);
            ApiQuery.add(uri, "status", status);
            ApiQuery.page(uri, page);
        });
    }

    public ProjectResponse get(long projectId) {
        return api.get("/api/projects/{projectId}", ProjectResponse.class, null, projectId);
    }

    public ProjectResponse create(long portfolioId, CreateProjectRequest request) {
        return api.post("/api/portfolios/{portfolioId}/projects", request, ProjectResponse.class, portfolioId);
    }

    public List<ProjectManagerOptionResponse> availableManagers() {
        return api.get("/api/project-managers", MANAGERS, null);
    }

    public ProjectResponse transfer(long projectId, long targetPortfolioId) {
        return api.patch("/api/projects/{projectId}/portfolio", new TransferProjectRequest(targetPortfolioId),
                ProjectResponse.class, projectId);
    }

    public ProjectResponse cancel(long projectId) {
        return api.postWithoutBody("/api/projects/{projectId}/cancel", ProjectResponse.class, null, projectId);
    }
}
