package com.example.portfolioui.view.report;

import com.example.portfolioui.client.query.ReportSelection;
import com.example.portfolioui.dto.report.ReportWarningCode;
import com.example.portfolioui.dto.report.ReportWarningResponse;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReportUiLabelsTest {
    @Test
    void singleDateAndPeriodDescribeSameSelectionSentToApi() {
        assertEquals("На дату 02.12.2026",
                ReportUiLabels.selection(ReportSelection.on(LocalDate.of(2026, 12, 2))));
        assertEquals("За период 01.11.2026 — 02.12.2026",
                ReportUiLabels.selection(ReportSelection.between(
                        LocalDate.of(2026, 11, 1), LocalDate.of(2026, 12, 2))));
    }

    @Test
    void warningNamesAffectedProjects() {
        ReportWarningResponse warning = new ReportWarningResponse(
                ReportWarningCode.PROJECTS_WITHOUT_EVM,
                "Не у всех проектов рассчитан EVM",
                List.of(10L, 15L));
        assertTrue(ReportUiLabels.warning(warning).contains("10, 15"));
        assertTrue(ReportUiLabels.warning(warning).contains("Не у всех"));
    }

    @Test
    void generatedAtHasReadableTimestamp() {
        assertEquals("02.12.2026 12:45", ReportUiLabels.generatedAt(
                OffsetDateTime.parse("2026-12-02T12:45:00+03:00")));
    }
}
