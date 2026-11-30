package com.example.portfolioapi.dto.analytics;

import com.example.portfolioapi.dto.evm.EarnedValueResponse;
import com.example.portfolioapi.dto.forecast.ForecastResponse;
import com.example.portfolioapi.dto.project.ProjectResponse;

import java.time.LocalDate;

public record ProjectAnalyticsResponse(
        ProjectResponse project,
        LocalDate reportDate,
        EarnedValueResponse evm,
        ForecastResponse forecast
) {
}
