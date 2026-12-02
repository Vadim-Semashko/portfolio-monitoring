package com.example.portfolioui.view.project;

import com.example.portfolioui.dto.evm.CalculationWarningResponse;
import com.example.portfolioui.dto.evm.CostDeviationStatus;
import com.example.portfolioui.dto.evm.IndexAssessment;
import com.example.portfolioui.dto.evm.ScheduleDeviationStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.stream.Collectors;

public final class AnalyticsUiLabels {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    private AnalyticsUiLabels() { }

    public static String date(LocalDate value) {
        return value == null ? "—" : DATE.format(value);
    }

    public static String money(BigDecimal value) {
        return value == null ? "—" : value.toPlainString() + " ден. ед.";
    }

    public static String ratio(BigDecimal value) {
        return value == null ? "— (нет данных)" : value.toPlainString();
    }

    public static String cost(CostDeviationStatus value) {
        if (value == null) return "Нет оценки";
        return switch (value) {
            case UNDER_BUDGET -> "Экономия относительно фактических затрат";
            case ON_BUDGET -> "Без отклонения по стоимости";
            case OVER_BUDGET -> "Перерасход";
        };
    }

    public static String schedule(ScheduleDeviationStatus value) {
        if (value == null) return "Нет оценки";
        return switch (value) {
            case AHEAD_OF_SCHEDULE -> "Опережение графика";
            case ON_SCHEDULE -> "По графику";
            case BEHIND_SCHEDULE -> "Отставание от графика";
        };
    }

    public static String index(IndexAssessment value) {
        if (value == null) return "Нет оценки";
        return switch (value) {
            case ABOVE_PLAN -> "Выше плана";
            case ON_PLAN -> "По плану";
            case BELOW_PLAN -> "Ниже плана";
            case UNAVAILABLE -> "Недостаточно данных";
        };
    }

    public static String warning(CalculationWarningResponse warning) {
        if (warning == null) return "";
        String message = warning.message() == null || warning.message().isBlank()
                ? warning.code() == null ? "Предупреждение" : warning.code().name()
                : warning.message();
        if (warning.affectedTaskIds() == null || warning.affectedTaskIds().isEmpty()) {
            return message;
        }
        return message + " · ID работ: " + warning.affectedTaskIds().stream()
                .map(String::valueOf).collect(Collectors.joining(", "));
    }
}
