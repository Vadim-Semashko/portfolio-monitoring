package com.example.portfolioui.dto.report;

import com.example.portfolioui.dto.evm.EarnedValueResponse;
import com.example.portfolioui.dto.forecast.ForecastResponse;
import java.time.LocalDate;

public record ProjectReportEntryResponse(
        LocalDate reportDate,
        EarnedValueResponse evm,
        ForecastResponse forecast
) {
}
