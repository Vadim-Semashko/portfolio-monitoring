package com.example.portfolioui.client.query;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class QueryParametersTest {
    @Test
    void validatesPageBounds() {
        assertThrows(IllegalArgumentException.class, () -> new PageQuery(-1, 20, List.of()));
        assertThrows(IllegalArgumentException.class, () -> new PageQuery(0, 0, List.of()));
        assertThrows(IllegalArgumentException.class, () -> new PageQuery(0, 101, List.of()));
        assertEquals(20, PageQuery.defaults().size());
    }

    @Test
    void requiresTwoDateBounds() {
        LocalDate date = LocalDate.of(2026, 11, 30);
        assertThrows(IllegalArgumentException.class, () -> new DateRange(date, null));
        assertThrows(IllegalArgumentException.class, () -> new DateRange(date, date.minusDays(1)));
        assertNotNull(DateRange.between(date, date));
    }

    @Test
    void reportDateAndPeriodAreMutuallyExclusive() {
        LocalDate date = LocalDate.of(2026, 11, 30);
        assertThrows(IllegalArgumentException.class, () -> new ReportSelection(null, null, null));
        assertThrows(IllegalArgumentException.class, () -> new ReportSelection(date, date, date));
        assertEquals(date, ReportSelection.on(date).reportDate());
        assertEquals(date, ReportSelection.between(date, date).fromDate());
    }
}
