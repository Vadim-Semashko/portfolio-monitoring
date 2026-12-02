package com.example.portfolioui.client;

import com.example.portfolioui.client.query.ApiQuery;
import com.example.portfolioui.client.query.DateRange;
import com.example.portfolioui.client.query.PageQuery;
import com.example.portfolioui.dto.common.PageResponse;
import com.example.portfolioui.dto.cost.ActualCostResponse;
import com.example.portfolioui.dto.cost.CreateActualCostRequest;
import com.example.portfolioui.dto.cost.UpdateActualCostRequest;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;

@Component
public class ActualCostApiClient {
    private static final ParameterizedTypeReference<PageResponse<ActualCostResponse>> PAGE = new ParameterizedTypeReference<>() {};
    private final ApiRequest api;

    public ActualCostApiClient(ApiRequest api) { this.api = api; }

    public PageResponse<ActualCostResponse> history(long taskId, DateRange range, PageQuery page) {
        return api.get("/api/tasks/{taskId}/costs", PAGE, uri -> {
            ApiQuery.range(uri, range);
            ApiQuery.page(uri, page);
        }, taskId);
    }

    public ActualCostResponse create(long taskId, CreateActualCostRequest request) {
        return api.post("/api/tasks/{taskId}/costs", request, ActualCostResponse.class, taskId);
    }

    public ActualCostResponse update(long taskId, long costId, UpdateActualCostRequest request) {
        return api.put("/api/tasks/{taskId}/costs/{costId}", request, ActualCostResponse.class, taskId, costId);
    }
}
