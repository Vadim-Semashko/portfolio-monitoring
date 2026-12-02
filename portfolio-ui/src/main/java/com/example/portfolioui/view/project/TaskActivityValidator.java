package com.example.portfolioui.view.project;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

public final class TaskActivityValidator {
    private static final BigDecimal MAX_AMOUNT_EXCLUSIVE = new BigDecimal("10000000000000");
    private static final BigDecimal HUNDRED = new BigDecimal("100");

    private TaskActivityValidator() { }

    public static BigDecimal parseDecimal(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        try {
            return new BigDecimal(text.strip().replace(',', '.'));
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    public static Map<String, String> validateProgress(
            LocalDate reportDate,
            BigDecimal percent,
            LocalDate projectStart,
            LocalDate today
    ) {
        Map<String, String> errors = new LinkedHashMap<>();
        validateDate(errors, "reportDate", reportDate, projectStart, today);
        if (percent == null) {
            errors.put("completionPercent", "Введите процент выполнения.");
        } else if (percent.signum() < 0 || percent.compareTo(HUNDRED) > 0) {
            errors.put("completionPercent", "Процент выполнения должен быть от 0 до 100.");
        } else if (percent.scale() > 2) {
            errors.put("completionPercent", "Допустимо не более двух знаков после запятой.");
        }
        return Map.copyOf(errors);
    }

    public static Map<String, String> validateCost(
            LocalDate costDate,
            BigDecimal amount,
            String description,
            LocalDate projectStart,
            LocalDate today
    ) {
        Map<String, String> errors = new LinkedHashMap<>();
        validateDate(errors, "costDate", costDate, projectStart, today);
        if (amount == null) {
            errors.put("amount", "Введите сумму затрат.");
        } else if (amount.signum() < 0) {
            errors.put("amount", "Сумма не может быть отрицательной.");
        } else if (amount.scale() > 2) {
            errors.put("amount", "Допустимо не более двух знаков после запятой.");
        } else if (amount.compareTo(MAX_AMOUNT_EXCLUSIVE) >= 0) {
            errors.put("amount", "Сумма превышает допустимое значение.");
        }
        if (description != null && description.length() > 2000) {
            errors.put("description", "Описание должно содержать не более 2000 символов.");
        }
        return Map.copyOf(errors);
    }

    public static Map<String, String> validatePeriod(LocalDate fromDate, LocalDate toDate) {
        Map<String, String> errors = new LinkedHashMap<>();
        if ((fromDate == null) != (toDate == null)) {
            errors.put("period", "Укажите обе границы периода или очистите обе даты.");
        } else if (fromDate != null && fromDate.isAfter(toDate)) {
            errors.put("period", "Начало периода не может быть позже окончания.");
        }
        return Map.copyOf(errors);
    }

    private static void validateDate(
            Map<String, String> errors,
            String field,
            LocalDate date,
            LocalDate projectStart,
            LocalDate today
    ) {
        if (date == null) {
            errors.put(field, "Укажите дату.");
        } else if (projectStart != null && date.isBefore(projectStart)) {
            errors.put(field, "Дата не может быть раньше начала проекта.");
        } else if (date.isAfter(today)) {
            errors.put(field, "Будущая дата недопустима.");
        }
    }
}
