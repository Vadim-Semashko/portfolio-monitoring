package com.example.portfolioui.dto.forecast;

import com.example.portfolioui.dto.evm.CalculationWarningResponse;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record ForecastResponse(
        Long id,
        Long projectId,
        Long calculationId,
        LocalDate reportDate,
        BigDecimal bac,
        BigDecimal cpi,
        BigDecimal spi,
        Integer plannedDuration,
        LocalDate plannedStartDate,
        LocalDate plannedEndDate,
        BigDecimal eac,
        Integer estimatedDuration,
        LocalDate estimatedEndDate,
        List<CalculationWarningResponse> warnings
) {
}
