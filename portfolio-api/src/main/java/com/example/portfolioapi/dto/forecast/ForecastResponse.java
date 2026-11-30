package com.example.portfolioapi.dto.forecast;

import com.example.portfolioapi.dto.evm.CalculationWarningResponse;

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
        BigDecimal eac,
        Integer plannedDuration,
        Integer estimatedDuration,
        LocalDate plannedStartDate,
        LocalDate plannedEndDate,
        LocalDate estimatedEndDate,
        List<CalculationWarningResponse> warnings
) {
    public ForecastResponse {
        warnings = warnings == null ? List.of() : List.copyOf(warnings);
    }
}
