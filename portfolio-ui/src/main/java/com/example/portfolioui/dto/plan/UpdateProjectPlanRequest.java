package com.example.portfolioui.dto.plan;

import java.time.LocalDate;

public record UpdateProjectPlanRequest(
        LocalDate plannedStartDate,
        LocalDate plannedEndDate
) {
}
