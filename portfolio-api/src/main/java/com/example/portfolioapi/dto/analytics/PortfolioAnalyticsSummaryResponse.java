package com.example.portfolioapi.dto.analytics;

public record PortfolioAnalyticsSummaryResponse(
        int totalProjects,
        int projectsWithEvm,
        int projectsWithoutEvm,
        int problematicProjects,
        int projectsWithForecast,
        int projectsWithEvmWithoutForecast,
        PortfolioEvmSummaryResponse evm,
        PortfolioForecastSummaryResponse forecast
) {
}
