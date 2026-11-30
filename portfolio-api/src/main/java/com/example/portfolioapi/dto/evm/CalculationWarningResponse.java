package com.example.portfolioapi.dto.evm;

import com.example.portfolioapi.entity.CalculationWarningCode;

import java.util.List;

public record CalculationWarningResponse(
        CalculationWarningCode code,
        String message,
        List<Long> affectedTaskIds
) {
    public CalculationWarningResponse {
        affectedTaskIds = affectedTaskIds == null ? List.of() : List.copyOf(affectedTaskIds);
    }
}
