package com.example.portfolioui.view.portfolio;

import com.example.portfolioui.dto.analytics.PortfolioAnalyticsSummaryResponse;
import com.example.portfolioui.dto.analytics.ProjectAnalyticsResponse;

public final class PortfolioAnalyticsUiLabels {
    private PortfolioAnalyticsUiLabels() {
    }

    public static String projectAssessment(ProjectAnalyticsResponse row) {
        if (row == null || row.evm() == null) {
            return "Нет расчёта EVM";
        }
        if (row.evm().assessment() == null || row.evm().assessment().problematic() == null) {
            return "Оценка недоступна";
        }
        return Boolean.TRUE.equals(row.evm().assessment().problematic())
                ? "Проблемный" : "Без негативных отклонений";
    }

    public static boolean problematic(ProjectAnalyticsResponse row) {
        return row != null && row.evm() != null && row.evm().assessment() != null
                && Boolean.TRUE.equals(row.evm().assessment().problematic());
    }

    public static String counts(PortfolioAnalyticsSummaryResponse summary) {
        if (summary == null) return "Сводка недоступна";
        return "Проектов по фильтрам: " + count(summary.totalProjects())
                + " · EVM: " + count(summary.projectsWithEvm())
                + " · без EVM: " + count(summary.projectsWithoutEvm())
                + " · проблемных: " + count(summary.problematicProjects())
                + " · с прогнозом: " + count(summary.projectsWithForecast())
                + " · EVM без прогноза: " + count(summary.projectsWithEvmWithoutForecast());
    }

    private static String count(Integer value) {
        return value == null ? "—" : value.toString();
    }
}
