package com.example.portfolioui.dto.evm;

import java.util.List;

public record CalculationWarningResponse(
        CalculationWarningCode code,
        String message,
        List<Long> affectedTaskIds
) {
}
