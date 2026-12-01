package com.example.portfolioui.view.portfolio;

import com.example.portfolioui.dto.portfolio.CreatePortfolioRequest;

import java.util.LinkedHashMap;
import java.util.Map;

public final class PortfolioFormValidator {

    private PortfolioFormValidator() {
    }

    public static Map<String, String> validate(CreatePortfolioRequest request) {
        Map<String, String> errors = new LinkedHashMap<>();
        if (request == null || request.name() == null || request.name().isBlank()) {
            errors.put("name", "Укажите название портфеля.");
        } else if (request.name().strip().length() > 150) {
            errors.put("name", "Название должно содержать не более 150 символов.");
        }
        return Map.copyOf(errors);
    }
}
