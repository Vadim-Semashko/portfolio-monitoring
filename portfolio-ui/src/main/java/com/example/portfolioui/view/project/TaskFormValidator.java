package com.example.portfolioui.view.project;

import com.example.portfolioui.dto.plan.ProjectPlanResponse;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

public final class TaskFormValidator {
    private TaskFormValidator() {
    }

    public static Map<String, String> validate(
            String name,
            LocalDate start,
            LocalDate end,
            BigDecimal cost,
            ProjectPlanResponse plan
    ) {
        Map<String, String> errors = new LinkedHashMap<>();
        if (name == null || name.isBlank()) {
            errors.put("name", "Введите название работы.");
        } else if (name.strip().length() > 150) {
            errors.put("name", "Название должно содержать не более 150 символов.");
        }
        if (start == null) {
            errors.put("startDate", "Укажите начало работы.");
        }
        if (end == null) {
            errors.put("endDate", "Укажите завершение работы.");
        }
        if (start != null && end != null && end.isBefore(start)) {
            errors.put("endDate", "Завершение не может быть раньше начала работы.");
        }
        if (plan != null && start != null && plan.plannedStartDate() != null
                && start.isBefore(plan.plannedStartDate())) {
            errors.put("startDate", "Начало работы должно быть в пределах плана.");
        }
        if (plan != null && end != null && plan.plannedEndDate() != null
                && end.isAfter(plan.plannedEndDate())) {
            errors.put("endDate", "Завершение работы должно быть в пределах плана.");
        }
        if (cost == null) {
            errors.put("cost", "Укажите плановую стоимость.");
        } else if (cost.signum() < 0) {
            errors.put("cost", "Стоимость не может быть отрицательной.");
        } else if (cost.scale() > 2) {
            errors.put("cost", "Стоимость должна содержать не более двух знаков после запятой.");
        } else if (cost.compareTo(new BigDecimal("10000000000000")) >= 0) {
            errors.put("cost", "Стоимость превышает допустимое значение.");
        }
        return Map.copyOf(errors);
    }

    public static BigDecimal parseCost(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return new BigDecimal(value.strip().replace(',', '.'));
        } catch (NumberFormatException exception) {
            return null;
        }
    }
}
