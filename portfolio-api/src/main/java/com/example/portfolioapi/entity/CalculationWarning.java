package com.example.portfolioapi.entity;

import java.util.List;

public record CalculationWarning(
        CalculationWarningCode code,
        String message,
        List<Long> affectedTaskIds
) {
    public CalculationWarning {
        affectedTaskIds = affectedTaskIds == null ? List.of() : List.copyOf(affectedTaskIds);
    }
}
