package com.example.portfolioui.dto.analytics;

public record PortfolioAnalyticsSummaryResponse(
        Integer totalProjects,
        Integer projectsWithEvm,
        Integer projectsWithoutEvm,
        Integer problematicProjects,
        Integer projectsWithForecast,
        Integer projectsWithEvmWithoutForecast,
        PortfolioEvmSummaryResponse evm,
        PortfolioForecastSummaryResponse forecast
) {
}
