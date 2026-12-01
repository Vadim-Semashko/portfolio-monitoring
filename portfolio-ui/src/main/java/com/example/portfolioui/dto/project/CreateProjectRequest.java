package com.example.portfolioui.dto.project;

import java.time.LocalDate;

public record CreateProjectRequest(
        Long managerId,
        String name,
        String description,
        LocalDate startDate,
        LocalDate endDate
) {
}
