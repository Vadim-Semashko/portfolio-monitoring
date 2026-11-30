package com.example.portfolioapi.dto.evm;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record EarnedValueResponse(
        Long id,
        Long projectId,
        LocalDate reportDate,
        BigDecimal bac,
        LocalDate plannedStartDate,
        LocalDate plannedEndDate,
        BigDecimal pv,
        BigDecimal ev,
        BigDecimal ac,
        BigDecimal cv,
        BigDecimal sv,
        BigDecimal cpi,
        BigDecimal spi,
        ProjectAssessmentResponse assessment,
        List<CalculationWarningResponse> warnings
) {
    public EarnedValueResponse {
        warnings = warnings == null ? List.of() : List.copyOf(warnings);
    }
}
