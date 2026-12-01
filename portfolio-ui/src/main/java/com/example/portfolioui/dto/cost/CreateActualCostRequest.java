package com.example.portfolioui.dto.cost;

import java.math.BigDecimal;
import java.time.LocalDate;

public record CreateActualCostRequest(
        LocalDate costDate,
        BigDecimal amount,
        String description
) {
}
