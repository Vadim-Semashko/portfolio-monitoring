package com.example.portfolioui.client;

import com.example.portfolioui.client.query.ApiQuery;
import com.example.portfolioui.client.query.PageQuery;
import com.example.portfolioui.dto.common.PageResponse;
import com.example.portfolioui.dto.task.CreateTaskRequest;
import com.example.portfolioui.dto.task.TaskResponse;
import com.example.portfolioui.dto.task.UpdateTaskRequest;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;

@Component
public class TaskApiClient {
    private static final ParameterizedTypeReference<PageResponse<TaskResponse>> PAGE = new ParameterizedTypeReference<>() {};
    private final ApiRequest api;

    public TaskApiClient(ApiRequest api) { this.api = api; }

    public PageResponse<TaskResponse> find(long planId, String search, PageQuery page) {
        return api.get("/api/plans/{planId}/tasks", PAGE, uri -> {
            ApiQuery.add(uri, "search", search);
            ApiQuery.page(uri, page);
        }, planId);
    }

    public TaskResponse create(long planId, CreateTaskRequest request) {
        return api.post("/api/plans/{planId}/tasks", request, TaskResponse.class, planId);
    }

    public TaskResponse update(long taskId, UpdateTaskRequest request) {
        return api.put("/api/tasks/{taskId}", request, TaskResponse.class, taskId);
    }
}
