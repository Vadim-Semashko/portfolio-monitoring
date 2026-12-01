package com.example.portfolioui.dto.report;

import com.example.portfolioui.dto.analytics.PortfolioAnalyticsSummaryResponse;
import com.example.portfolioui.dto.analytics.ProjectAnalyticsResponse;
import java.time.LocalDate;
import java.util.List;

public record PortfolioReportSnapshotResponse(
        LocalDate reportDate,
        PortfolioAnalyticsSummaryResponse summary,
        List<ProjectAnalyticsResponse> projects
) {
}
