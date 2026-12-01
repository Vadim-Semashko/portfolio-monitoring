package com.example.portfolioui.view.project;

import com.example.portfolioui.dto.project.ProjectResponse;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

public final class PlanFormValidator {
    private PlanFormValidator() {
    }

    public static Map<String, String> validate(
            LocalDate start, LocalDate end, ProjectResponse project
    ) {
        Map<String, String> errors = new LinkedHashMap<>();
        if (start == null) {
            errors.put("startDate", "Укажите начало плана.");
        }
        if (end == null) {
            errors.put("endDate", "Укажите завершение плана.");
        }
        if (start != null && end != null && end.isBefore(start)) {
            errors.put("endDate", "Завершение плана не может быть раньше его начала.");
        }
        if (project != null && project.startDate() != null && start != null
                && start.isBefore(project.startDate())) {
            errors.put("startDate", "Начало плана не может быть раньше начала проекта.");
        }
        if (project != null && project.endDate() != null && end != null
                && end.isAfter(project.endDate())) {
            errors.put("endDate", "Завершение плана не может быть позже завершения проекта.");
        }
        return Map.copyOf(errors);
    }
}
