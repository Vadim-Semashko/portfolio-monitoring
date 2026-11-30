package com.example.portfolioapi.dto.report;

import com.example.portfolioapi.dto.evm.EarnedValueResponse;
import com.example.portfolioapi.dto.forecast.ForecastResponse;

import java.time.LocalDate;

public record ProjectReportEntryResponse(
        LocalDate reportDate,
        EarnedValueResponse evm,
        ForecastResponse forecast
) {
}
