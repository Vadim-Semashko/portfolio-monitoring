package com.example.portfolioui.view.project;

import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class AnalyticsChartSvgTest {
    @Test
    void signedBarsAndMissingValuesAreRepresentedSeparately() {
        String svg = AnalyticsChartSvg.bars(List.of(
                new AnalyticsChartSvg.Bar("CV", BigDecimal.valueOf(-20), AnalyticsChartSvg.NEGATIVE),
                new AnalyticsChartSvg.Bar("SV", BigDecimal.valueOf(30), AnalyticsChartSvg.POSITIVE),
                new AnalyticsChartSvg.Bar("EAC", null, AnalyticsChartSvg.NEUTRAL)));
        assertTrue(svg.contains("-20"));
        assertTrue(svg.contains("30"));
        assertTrue(svg.contains("Нет данных"));
        assertFalse(svg.contains("NaN"));
        assertFalse(svg.contains("Infinity"));
        assertEquals(3, count(svg, "<rect "));
    }

    @Test
    void oneSavedDateIsRenderedAsPointsWithoutInventingAnotherDate() {
        String svg = AnalyticsChartSvg.trend(List.of(new AnalyticsChartSvg.Point(
                LocalDate.of(2026, 11, 10), BigDecimal.TEN, BigDecimal.ONE, null)));
        assertEquals(2, count(svg, "<circle "));
        assertTrue(svg.contains("10.11.26"));
        assertFalse(svg.contains("NaN"));
    }

    @Test
    void trendIsChronologicalAndDoesNotJoinAcrossMissingValues() {
        LocalDate day = LocalDate.of(2026, 11, 1);
        String svg = AnalyticsChartSvg.trend(List.of(
                new AnalyticsChartSvg.Point(day.plusDays(8), BigDecimal.TEN, null, null),
                new AnalyticsChartSvg.Point(day.plusDays(2), null, null, null),
                new AnalyticsChartSvg.Point(day, BigDecimal.ZERO, null, null)));
        assertTrue(svg.indexOf("01.11.26") < svg.indexOf("09.11.26"));
        assertEquals(2, count(svg, "<circle "));
        assertFalse(svg.contains("stroke=\"" + AnalyticsChartSvg.PLAN + "\" stroke-width=\"2.30\""));
    }

    @Test
    void zerosAndEmptyHistoryHaveValidCoordinates() {
        String bars = AnalyticsChartSvg.bars(List.of(new AnalyticsChartSvg.Bar("PV", BigDecimal.ZERO, AnalyticsChartSvg.PLAN)));
        assertTrue(bars.contains("<circle "));
        String trend = AnalyticsChartSvg.trend(List.of(new AnalyticsChartSvg.Point(LocalDate.of(2026, 11, 1),
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO)));
        assertFalse((bars + trend).contains("NaN"));
        assertFalse((bars + trend).contains("Infinity"));
        assertTrue(AnalyticsChartSvg.trend(List.of()).endsWith("</svg>"));
    }

    private static int count(String value, String needle) {
        return (value.length() - value.replace(needle, "").length()) / needle.length();
    }
}
