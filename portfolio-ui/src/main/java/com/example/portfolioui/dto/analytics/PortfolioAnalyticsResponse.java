package com.example.portfolioui.dto.analytics;

import com.example.portfolioui.dto.portfolio.PortfolioResponse;
import java.time.LocalDate;
import com.example.portfolioui.dto.common.PageResponse;
import com.example.portfolioui.dto.common.PageResponse;

public record PortfolioAnalyticsResponse(
        PortfolioResponse portfolio,
        LocalDate reportDate,
        PortfolioAnalyticsSummaryResponse summary,
        PageResponse<ProjectAnalyticsResponse> projects
) {
}
