package com.example.portfolioui.dto.portfolio;

import java.time.OffsetDateTime;

public record PortfolioResponse(
        Long id,
        String name,
        String description,
        Long managerId,
        String managerName,
        OffsetDateTime createdAt
) {
}
