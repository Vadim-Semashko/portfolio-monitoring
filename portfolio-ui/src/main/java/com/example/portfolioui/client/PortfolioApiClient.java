package com.example.portfolioui.client;

import com.example.portfolioui.client.query.ApiQuery;
import com.example.portfolioui.client.query.PageQuery;
import com.example.portfolioui.dto.common.PageResponse;
import com.example.portfolioui.dto.portfolio.CreatePortfolioRequest;
import com.example.portfolioui.dto.portfolio.PortfolioResponse;
import com.example.portfolioui.dto.project.ProjectResponse;
import com.example.portfolioui.dto.project.ProjectStatus;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;

@Component
public class PortfolioApiClient {
    private static final ParameterizedTypeReference<PageResponse<PortfolioResponse>> PORTFOLIO_PAGE = new ParameterizedTypeReference<>() {};
    private static final ParameterizedTypeReference<PageResponse<ProjectResponse>> PROJECT_PAGE = new ParameterizedTypeReference<>() {};
    private final ApiRequest api;

    public PortfolioApiClient(ApiRequest api) { this.api = api; }

    public PageResponse<PortfolioResponse> find(String search, PageQuery page) {
        return api.get("/api/portfolios", PORTFOLIO_PAGE, uri -> {
            ApiQuery.add(uri, "search", search);
            ApiQuery.page(uri, page);
        });
    }

    public PortfolioResponse get(long portfolioId) {
        return api.get("/api/portfolios/{portfolioId}", PortfolioResponse.class, null, portfolioId);
    }

    public PortfolioResponse create(CreatePortfolioRequest request) {
        return api.post("/api/portfolios", request, PortfolioResponse.class);
    }

    public PageResponse<ProjectResponse> projects(long portfolioId, String search,
            Long managerId, ProjectStatus status, PageQuery page) {
        return api.get("/api/portfolios/{portfolioId}/projects", PROJECT_PAGE, uri -> {
            ApiQuery.add(uri, "search", search);
            ApiQuery.add(uri, "managerId", managerId);
            ApiQuery.add(uri, "status", status);
            ApiQuery.page(uri, page);
        }, portfolioId);
    }
}
