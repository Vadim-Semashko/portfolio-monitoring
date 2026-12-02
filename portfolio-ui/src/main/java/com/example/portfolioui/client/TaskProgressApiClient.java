package com.example.portfolioui.client;

import com.example.portfolioui.client.query.ApiQuery;
import com.example.portfolioui.client.query.DateRange;
import com.example.portfolioui.client.query.PageQuery;
import com.example.portfolioui.dto.common.PageResponse;
import com.example.portfolioui.dto.progress.SaveTaskProgressRequest;
import com.example.portfolioui.dto.progress.TaskProgressResponse;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;

@Component
public class TaskProgressApiClient {
    private static final ParameterizedTypeReference<PageResponse<TaskProgressResponse>> PAGE = new ParameterizedTypeReference<>() {};
    private final ApiRequest api;

    public TaskProgressApiClient(ApiRequest api) { this.api = api; }

    public PageResponse<TaskProgressResponse> history(long taskId, DateRange range, PageQuery page) {
        return api.get("/api/tasks/{taskId}/progress", PAGE, uri -> {
            ApiQuery.range(uri, range);
            ApiQuery.page(uri, page);
        }, taskId);
    }

    public TaskProgressResponse save(long taskId, SaveTaskProgressRequest request) {
        return api.put("/api/tasks/{taskId}/progress", request, TaskProgressResponse.class, taskId);
    }
}
