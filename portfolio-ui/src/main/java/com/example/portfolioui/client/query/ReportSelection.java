package com.example.portfolioui.client.query;

import java.time.LocalDate;
import java.util.Objects;

public record ReportSelection(LocalDate reportDate, LocalDate fromDate, LocalDate toDate) {
    public ReportSelection {
        boolean hasDate = reportDate != null;
        boolean hasRange = fromDate != null && toDate != null;
        if (hasDate == hasRange || (fromDate == null) != (toDate == null)) {
            throw new IllegalArgumentException("Укажите либо отчётную дату, либо границы периода");
        }
        if (hasRange && fromDate.isAfter(toDate)) {
            throw new IllegalArgumentException("Начало периода не может быть позже конца");
        }
    }

    public static ReportSelection on(LocalDate date) {
        return new ReportSelection(Objects.requireNonNull(date), null, null);
    }

    public static ReportSelection between(LocalDate from, LocalDate to) {
        return new ReportSelection(null, Objects.requireNonNull(from), Objects.requireNonNull(to));
    }
}
