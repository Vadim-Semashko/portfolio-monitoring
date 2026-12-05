package com.example.portfolioui.view.report;

import com.example.portfolioui.client.query.ReportSelection;

import java.time.LocalDate;
import java.util.Objects;

public final class ReportCriteriaValidator {
    private ReportCriteriaValidator() { }

    public static ReportSelection validate(
            ReportMode mode,
            LocalDate reportDate,
            LocalDate fromDate,
            LocalDate toDate,
            LocalDate today
    ) {
        Objects.requireNonNull(today, "today");
        if (mode == null) {
            throw new IllegalArgumentException("Выберите режим формирования отчёта.");
        }
        if (mode == ReportMode.ON_DATE) {
            if (reportDate == null) {
                throw new IllegalArgumentException("Укажите отчётную дату.");
            }
            if (reportDate.isAfter(today)) {
                throw new IllegalArgumentException("Отчётная дата не может быть в будущем.");
            }
            return ReportSelection.on(reportDate);
        }
        if (fromDate == null || toDate == null) {
            throw new IllegalArgumentException("Укажите начало и конец периода.");
        }
        if (fromDate.isAfter(toDate)) {
            throw new IllegalArgumentException("Начало периода не может быть позже конца.");
        }
        if (toDate.isAfter(today)) {
            throw new IllegalArgumentException("Период отчёта не может заканчиваться в будущем.");
        }
        return ReportSelection.between(fromDate, toDate);
    }
}
