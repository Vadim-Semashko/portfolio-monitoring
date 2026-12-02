package com.example.portfolioui.view.project;

import com.example.portfolioui.dto.project.ProjectStatus;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AnalyticsUiRulesTest {
    @Test
    void cancelledProjectsRemainReadableButCannotBeRecalculated() {
        assertFalse(AnalyticsUiRules.canCalculate(ProjectStatus.CANCELLED));
        assertTrue(AnalyticsUiRules.canCalculate(ProjectStatus.PLANNED));
        assertTrue(AnalyticsUiRules.canCalculate(ProjectStatus.IN_PROGRESS));
        assertTrue(AnalyticsUiRules.canCalculate(ProjectStatus.COMPLETED));
    }

    @Test
    void reportDateMustBeWithinValidBounds() {
        LocalDate start = LocalDate.of(2026, 1, 1);
        LocalDate now = LocalDate.of(2026, 12, 2);
        assertNotNull(AnalyticsUiRules.reportDateError(null, start, now));
        assertNotNull(AnalyticsUiRules.reportDateError(start.minusDays(1), start, now));
        assertNotNull(AnalyticsUiRules.reportDateError(now.plusDays(1), start, now));
        assertNull(AnalyticsUiRules.reportDateError(now, start, now));
    }

    @Test
    void periodRequiresBothOrderedDates() {
        LocalDate start = LocalDate.of(2026, 1, 1);
        LocalDate end = LocalDate.of(2026, 2, 1);
        assertNull(AnalyticsUiRules.periodError(null, null));
        assertNull(AnalyticsUiRules.periodError(start, end));
        assertNotNull(AnalyticsUiRules.periodError(start, null));
        assertNotNull(AnalyticsUiRules.periodError(null, end));
        assertNotNull(AnalyticsUiRules.periodError(end, start));
    }
}
