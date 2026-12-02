package com.example.portfolioui.view.project;

import com.example.portfolioui.dto.project.ProjectStatus;

import java.time.LocalDate;

public final class AnalyticsUiRules {
    private AnalyticsUiRules() { }

    public static boolean canCalculate(ProjectStatus status) {
        return status != null && status != ProjectStatus.CANCELLED;
    }

    public static String reportDateError(LocalDate date, LocalDate projectStart, LocalDate today) {
        if (date == null) return "Выберите отчётную дату.";
        if (projectStart != null && date.isBefore(projectStart)) {
            return "Отчётная дата не может предшествовать началу проекта.";
        }
        if (date.isAfter(today)) return "Отчётная дата не может находиться в будущем.";
        return null;
    }

    public static String periodError(LocalDate fromDate, LocalDate toDate) {
        if ((fromDate == null) != (toDate == null)) {
            return "Для фильтра по периоду укажите обе даты.";
        }
        if (fromDate != null && fromDate.isAfter(toDate)) {
            return "Дата начала периода не может быть позже даты окончания.";
        }
        return null;
    }
}
