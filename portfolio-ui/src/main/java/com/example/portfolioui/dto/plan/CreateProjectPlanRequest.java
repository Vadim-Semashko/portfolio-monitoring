package com.example.portfolioui.dto.plan;

import java.time.LocalDate;

public record CreateProjectPlanRequest(
        LocalDate plannedStartDate,
        LocalDate plannedEndDate
) {
}
