package com.example.portfolioui.client;

import com.example.portfolioui.client.query.ApiQuery;
import com.example.portfolioui.client.query.PortfolioAnalyticsQuery;
import com.example.portfolioui.dto.analytics.PortfolioAnalyticsResponse;
import com.example.portfolioui.dto.analytics.ProjectAnalyticsResponse;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.Objects;

@Component
public class AnalyticsApiClient {
    private final ApiRequest api;

    public AnalyticsApiClient(ApiRequest api) { this.api = api; }

    public ProjectAnalyticsResponse project(long projectId, LocalDate reportDate) {
        return api.get("/api/projects/{projectId}/analytics", ProjectAnalyticsResponse.class,
                uri -> ApiQuery.add(uri, "reportDate", reportDate), projectId);
    }

    public PortfolioAnalyticsResponse portfolio(long portfolioId, PortfolioAnalyticsQuery query) {
        Objects.requireNonNull(query);
        return api.get("/api/portfolios/{portfolioId}/analytics", PortfolioAnalyticsResponse.class, uri -> {
            ApiQuery.add(uri, "reportDate", query.reportDate());
            ApiQuery.add(uri, "search", query.search());
            ApiQuery.add(uri, "managerId", query.managerId());
            ApiQuery.add(uri, "projectStatus", query.projectStatus());
            ApiQuery.add(uri, "problematicOnly", query.problematicOnly());
            ApiQuery.page(uri, query.page());
        }, portfolioId);
    }
}
