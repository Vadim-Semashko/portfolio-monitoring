package com.example.portfolioapi.dto.report;

import com.example.portfolioapi.dto.analytics.PortfolioAnalyticsSummaryResponse;
import com.example.portfolioapi.dto.analytics.ProjectAnalyticsResponse;

import java.time.LocalDate;
import java.util.List;

public record PortfolioReportSnapshotResponse(
        LocalDate reportDate,
        PortfolioAnalyticsSummaryResponse summary,
        List<ProjectAnalyticsResponse> projects
) {

    public PortfolioReportSnapshotResponse {
        projects = projects == null ? List.of() : List.copyOf(projects);
    }

}
