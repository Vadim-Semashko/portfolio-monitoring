package com.example.portfolioui.view.report;

import com.example.portfolioui.client.query.ReportSelection;
import com.example.portfolioui.dto.report.ReportWarningResponse;
import com.example.portfolioui.view.project.AnalyticsUiLabels;

import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.stream.Collectors;

public final class ReportUiLabels {
    private static final DateTimeFormatter GENERATED = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    private ReportUiLabels() { }

    public static String selection(ReportSelection value) {
        if (value.reportDate() != null) {
            return "На дату " + AnalyticsUiLabels.date(value.reportDate());
        }
        return "За период " + AnalyticsUiLabels.date(value.fromDate())
                + " — " + AnalyticsUiLabels.date(value.toDate());
    }

    public static String generatedAt(OffsetDateTime value) {
        return value == null ? "—" : GENERATED.format(value);
    }

    public static String warning(ReportWarningResponse warning) {
        if (warning == null) return "";
        String message = warning.message();
        if (message == null || message.isBlank()) {
            message = switch (warning.code()) {
                case HISTORICAL_PORTFOLIO_MEMBERSHIP_NOT_TRACKED -> "Исторический состав портфеля не отслеживается";
                case PROJECTS_WITHOUT_EVM -> "Есть проекты без расчётов EVM";
                case PROJECTS_WITHOUT_FORECAST -> "Есть проекты без прогнозов";
                case null -> "Предупреждение";
            };
        }
        if (warning.affectedProjectIds() == null || warning.affectedProjectIds().isEmpty()) {
            return message;
        }
        return message + " · ID проектов: " + warning.affectedProjectIds().stream()
                .map(String::valueOf).collect(Collectors.joining(", "));
    }
}
