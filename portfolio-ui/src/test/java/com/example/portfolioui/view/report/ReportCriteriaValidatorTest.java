package com.example.portfolioui.view.report;

import com.example.portfolioui.client.query.ReportSelection;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ReportCriteriaValidatorTest {
    private final LocalDate today = LocalDate.of(2026, 12, 2);

    @Test
    void singleDateIsOnlyCriteria() {
        ReportSelection result = ReportCriteriaValidator.validate(
                ReportMode.ON_DATE, today.minusDays(1), today.minusMonths(1), today, today);
        assertEquals(today.minusDays(1), result.reportDate());
        assertNull(result.fromDate());
        assertNull(result.toDate());
    }

    @Test
    void periodIsInclusiveAndHasNoReportDate() {
        LocalDate from = today.minusDays(20);
        ReportSelection result = ReportCriteriaValidator.validate(
                ReportMode.PERIOD, today, from, today, today);
        assertNull(result.reportDate());
        assertEquals(from, result.fromDate());
        assertEquals(today, result.toDate());
    }

    @Test
    void rejectsMissingDatesFutureDatesAndInvalidRange() {
        assertThrows(IllegalArgumentException.class, () -> ReportCriteriaValidator.validate(
                ReportMode.ON_DATE, null, null, null, today));
        assertThrows(IllegalArgumentException.class, () -> ReportCriteriaValidator.validate(
                ReportMode.ON_DATE, today.plusDays(1), null, null, today));
        assertThrows(IllegalArgumentException.class, () -> ReportCriteriaValidator.validate(
                ReportMode.PERIOD, null, today.minusDays(1), null, today));
        assertThrows(IllegalArgumentException.class, () -> ReportCriteriaValidator.validate(
                ReportMode.PERIOD, null, today, today.minusDays(1), today));
        assertThrows(IllegalArgumentException.class, () -> ReportCriteriaValidator.validate(
                ReportMode.PERIOD, null, today.minusDays(1), today.plusDays(1), today));
    }

    @Test
    void acceptsExactlyTodayForSingleDateOrEndOfPeriod() {
        assertEquals(today, ReportCriteriaValidator.validate(
                ReportMode.ON_DATE, today, null, null, today).reportDate());
        assertEquals(today, ReportCriteriaValidator.validate(
                ReportMode.PERIOD, null, today, today, today).toDate());
    }
}
