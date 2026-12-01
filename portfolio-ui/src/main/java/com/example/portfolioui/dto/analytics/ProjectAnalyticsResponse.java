package com.example.portfolioui.dto.analytics;

import com.example.portfolioui.dto.evm.EarnedValueResponse;
import com.example.portfolioui.dto.forecast.ForecastResponse;
import com.example.portfolioui.dto.project.ProjectResponse;
import java.time.LocalDate;

public record ProjectAnalyticsResponse(
        ProjectResponse project,
        LocalDate reportDate,
        EarnedValueResponse evm,
        ForecastResponse forecast
) {
}
