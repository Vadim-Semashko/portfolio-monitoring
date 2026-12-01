package com.example.portfolioui.client.query;

import com.example.portfolioui.dto.project.ProjectStatus;

import java.time.LocalDate;
import java.util.Objects;

public record PortfolioAnalyticsQuery(
        LocalDate reportDate,
        String search,
        Long managerId,
        ProjectStatus projectStatus,
        boolean problematicOnly,
        PageQuery page
) {
    public PortfolioAnalyticsQuery {
        Objects.requireNonNull(reportDate, "Нужна отчётная дата");
        page = page == null ? PageQuery.defaults() : page;
    }

    public static PortfolioAnalyticsQuery on(LocalDate date) {
        return new PortfolioAnalyticsQuery(date, null, null, null, false, PageQuery.defaults());
    }
}
