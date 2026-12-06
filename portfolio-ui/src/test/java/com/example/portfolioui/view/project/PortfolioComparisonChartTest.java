package com.example.portfolioui.view.project;

import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PortfolioComparisonChartTest {
    @Test
    void pairedIndicesUseCommonReferenceAndKeepLabelsEscaped() {
        String svg = AnalyticsChartSvg.compareIndices(List.of(
                new AnalyticsChartSvg.IndexRow("Проект <A> & B", new BigDecimal("0.8"), new BigDecimal("1.2"))));
        assertTrue(svg.contains("Проект &lt;A&gt; &amp; B"));
        assertTrue(svg.contains("Норма = 1"));
        assertTrue(svg.contains("stroke-dasharray=\"4 4\""));
        assertTrue(svg.contains("0,8"));
        assertTrue(svg.contains("1,2"));
        assertEquals(3, count(svg, "<rect "));
    }

    @Test
    void missingAndZeroIndicesRemainDistinct() {
        String svg = AnalyticsChartSvg.compareIndices(List.of(
                new AnalyticsChartSvg.IndexRow("Проект", BigDecimal.ZERO, null),
                new AnalyticsChartSvg.IndexRow("Без расчёта", null, null)));
        assertEquals(3, count(svg, "Нет данных"));
        assertEquals(1, count(svg, "<circle "));
        assertFalse(svg.contains("NaN"));
        assertFalse(svg.contains("Infinity"));
    }

    @Test
    void longLabelsAreShortenedAndLargeValuesHaveValidCoordinates() {
        String svg = AnalyticsChartSvg.compareIndices(List.of(new AnalyticsChartSvg.IndexRow(
                "Очень длинное наименование проекта с дополнительным описанием", new BigDecimal("999999.99"), BigDecimal.ONE)));
        assertTrue(svg.contains("…"));
        assertFalse(svg.contains("с дополнительным описанием"));
        assertFalse(svg.contains("NaN"));
        assertFalse(svg.contains("Infinity"));
    }

    @Test
    void emptyComparisonIsValidSvg() {
        String svg = AnalyticsChartSvg.compareIndices(List.of());
        assertTrue(svg.startsWith("<svg"));
        assertTrue(svg.endsWith("</svg>"));
        assertFalse(svg.contains("NaN"));
    }

    private static int count(String value, String needle) {
        return (value.length() - value.replace(needle, "").length()) / needle.length();
    }
}
