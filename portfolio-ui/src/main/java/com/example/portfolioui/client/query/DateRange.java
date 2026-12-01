package com.example.portfolioui.client.query;

import java.time.LocalDate;

public record DateRange(LocalDate fromDate, LocalDate toDate) {
    public DateRange {
        if ((fromDate == null) != (toDate == null)) {
            throw new IllegalArgumentException("Начало и конец периода нужно задавать вместе");
        }
        if (fromDate != null && fromDate.isAfter(toDate)) {
            throw new IllegalArgumentException("Начало периода не может быть позже конца");
        }
    }

    public static DateRange all() {
        return new DateRange(null, null);
    }

    public static DateRange between(LocalDate fromDate, LocalDate toDate) {
        return new DateRange(fromDate, toDate);
    }
}
