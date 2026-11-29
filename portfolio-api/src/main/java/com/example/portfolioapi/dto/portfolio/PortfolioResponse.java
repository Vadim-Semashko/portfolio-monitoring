package com.example.portfolioapi.dto.portfolio;

import java.time.OffsetDateTime;

public record PortfolioResponse(
        Long id,
        Long managerId,
        String managerName,
        String name,
        String description,
        OffsetDateTime createdAt
) {
}
