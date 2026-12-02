package com.example.portfolioui.view.project;

import com.example.portfolioui.dto.evm.CalculationWarningCode;
import com.example.portfolioui.dto.evm.CalculationWarningResponse;
import com.example.portfolioui.dto.evm.CostDeviationStatus;
import com.example.portfolioui.dto.evm.IndexAssessment;
import com.example.portfolioui.dto.evm.ScheduleDeviationStatus;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AnalyticsUiLabelsTest {
    @Test
    void missingMetricsAreShownAsUnavailableNotZero() {
        assertEquals("—", AnalyticsUiLabels.money(null));
        assertEquals("— (нет данных)", AnalyticsUiLabels.ratio(null));
        assertEquals("0.00 ден. ед.", AnalyticsUiLabels.money(new BigDecimal("0.00")));
    }

    @Test
    void formatDatesAndAssessments() {
        assertEquals("02.12.2026", AnalyticsUiLabels.date(LocalDate.of(2026, 12, 2)));
        assertEquals("Перерасход", AnalyticsUiLabels.cost(CostDeviationStatus.OVER_BUDGET));
        assertEquals("Отставание от графика",
                AnalyticsUiLabels.schedule(ScheduleDeviationStatus.BEHIND_SCHEDULE));
        assertEquals("Недостаточно данных", AnalyticsUiLabels.index(IndexAssessment.UNAVAILABLE));
    }

    @Test
    void warningIncludesAffectedTaskIds() {
        var warning = new CalculationWarningResponse(
                CalculationWarningCode.MISSING_PROGRESS_DATA,
                "Нет записей выполнения",
                List.of(12L, 15L)
        );
        assertTrue(AnalyticsUiLabels.warning(warning).contains("Нет записей выполнения"));
        assertTrue(AnalyticsUiLabels.warning(warning).contains("12, 15"));
    }
}
