package com.example.portfolioui.dto.project;

import java.time.LocalDate;

public record ProjectResponse(
        Long id,
        Long portfolioId,
        String portfolioName,
        Long managerId,
        String managerName,
        String name,
        String description,
        LocalDate startDate,
        LocalDate endDate,
        ProjectStatus status
) {
}
