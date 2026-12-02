package com.example.portfolioui.client;

import com.example.portfolioui.dto.plan.CreateProjectPlanRequest;
import com.example.portfolioui.dto.plan.ProjectPlanResponse;
import com.example.portfolioui.dto.plan.UpdateProjectPlanRequest;
import org.springframework.stereotype.Component;

@Component
public class ProjectPlanApiClient {
    private final ApiRequest api;

    public ProjectPlanApiClient(ApiRequest api) { this.api = api; }

    public ProjectPlanResponse get(long projectId) {
        return api.get("/api/projects/{projectId}/plan", ProjectPlanResponse.class, null, projectId);
    }

    public ProjectPlanResponse create(long projectId, CreateProjectPlanRequest request) {
        return api.post("/api/projects/{projectId}/plan", request, ProjectPlanResponse.class, projectId);
    }

    public ProjectPlanResponse update(long projectId, UpdateProjectPlanRequest request) {
        return api.put("/api/projects/{projectId}/plan", request, ProjectPlanResponse.class, projectId);
    }
}
