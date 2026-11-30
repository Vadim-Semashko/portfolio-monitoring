package com.example.portfolioapi.dto.analytics;

import com.example.portfolioapi.dto.common.PageResponse;
import com.example.portfolioapi.dto.portfolio.PortfolioResponse;

import java.time.LocalDate;

public record PortfolioAnalyticsResponse(
        PortfolioResponse portfolio,
        LocalDate reportDate,
        PortfolioAnalyticsSummaryResponse summary,
        PageResponse<ProjectAnalyticsResponse> projects
) {
}
