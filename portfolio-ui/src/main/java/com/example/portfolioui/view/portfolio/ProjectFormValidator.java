package com.example.portfolioui.view.portfolio;

import com.example.portfolioui.dto.project.CreateProjectRequest;

import java.util.LinkedHashMap;
import java.util.Map;

public final class ProjectFormValidator {

    private ProjectFormValidator() {
    }

    public static Map<String, String> validate(CreateProjectRequest request) {
        Map<String, String> errors = new LinkedHashMap<>();
        if (request == null) {
            errors.put("name", "Заполните параметры проекта.");
            return Map.copyOf(errors);
        }
        if (request.name() == null || request.name().isBlank()) {
            errors.put("name", "Укажите название проекта.");
        } else if (request.name().strip().length() > 150) {
            errors.put("name", "Название должно содержать не более 150 символов.");
        }
        if (request.managerId() == null || request.managerId() <= 0) {
            errors.put("managerId", "Выберите руководителя проекта.");
        }
        if (request.startDate() == null) {
            errors.put("startDate", "Укажите дату начала проекта.");
        }
        if (request.endDate() == null) {
            errors.put("endDate", "Укажите дату завершения проекта.");
        } else if (request.startDate() != null && request.endDate().isBefore(request.startDate())) {
            errors.put("endDate", "Дата завершения не может быть раньше даты начала.");
        }
        return Map.copyOf(errors);
    }
}
