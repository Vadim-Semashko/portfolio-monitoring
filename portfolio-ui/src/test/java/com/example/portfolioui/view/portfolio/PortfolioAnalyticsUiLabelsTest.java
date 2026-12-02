package com.example.portfolioui.view.portfolio;

import com.example.portfolioui.dto.analytics.PortfolioAnalyticsSummaryResponse;
import com.example.portfolioui.dto.analytics.ProjectAnalyticsResponse;
import com.example.portfolioui.dto.evm.EarnedValueResponse;
import com.example.portfolioui.dto.evm.ProjectAssessmentResponse;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PortfolioAnalyticsUiLabelsTest {
    @Test
    void distinguishesMissingEvmFromNonProblematicProject() {
        ProjectAnalyticsResponse missing = new ProjectAnalyticsResponse(null, null, null, null);
        assertEquals("Нет расчёта EVM", PortfolioAnalyticsUiLabels.projectAssessment(missing));
        assertFalse(PortfolioAnalyticsUiLabels.problematic(missing));

        ProjectAnalyticsResponse withoutAssessment = new ProjectAnalyticsResponse(
                null, null, evm(null), null);
        assertEquals("Оценка недоступна", PortfolioAnalyticsUiLabels.projectAssessment(withoutAssessment));
        assertFalse(PortfolioAnalyticsUiLabels.problematic(withoutAssessment));

        ProjectAnalyticsResponse good = new ProjectAnalyticsResponse(null, null,
                evm(new ProjectAssessmentResponse(null, null, null, null, false)), null);
        assertEquals("Без негативных отклонений", PortfolioAnalyticsUiLabels.projectAssessment(good));
        assertFalse(PortfolioAnalyticsUiLabels.problematic(good));

        ProjectAnalyticsResponse bad = new ProjectAnalyticsResponse(null, null,
                evm(new ProjectAssessmentResponse(null, null, null, null, true)), null);
        assertEquals("Проблемный", PortfolioAnalyticsUiLabels.projectAssessment(bad));
        assertTrue(PortfolioAnalyticsUiLabels.problematic(bad));
    }

    @Test
    void summaryShowsMissingEvmAndMissingForecastCounts() {
        PortfolioAnalyticsSummaryResponse summary = new PortfolioAnalyticsSummaryResponse(
                10, 6, 4, 2, 3, 3, null, null);
        String text = PortfolioAnalyticsUiLabels.counts(summary);
        assertTrue(text.contains("Проектов по фильтрам: 10"));
        assertTrue(text.contains("без EVM: 4"));
        assertTrue(text.contains("проблемных: 2"));
        assertTrue(text.contains("EVM без прогноза: 3"));
        assertEquals("Сводка недоступна", PortfolioAnalyticsUiLabels.counts(null));
    }

    private EarnedValueResponse evm(ProjectAssessmentResponse assessment) {
        return new EarnedValueResponse(null, null, null,
                null, null, null, null, null, null, null, null, null, null,
                assessment, null);
    }
}
