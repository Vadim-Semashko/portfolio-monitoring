package com.example.portfolioui.dto.task;

import java.math.BigDecimal;
import java.time.LocalDate;

public record UpdateTaskRequest(
        String name,
        String description,
        LocalDate plannedStartDate,
        LocalDate plannedEndDate,
        BigDecimal plannedCost
) {
}
