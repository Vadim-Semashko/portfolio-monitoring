package com.example.portfolioui.view.admin;

import com.example.portfolioui.dto.user.CreateUserRequest;
import com.example.portfolioui.dto.user.UpdateUserRequest;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;

public final class UserFormValidator {

    private static final Pattern EMAIL = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");

    private UserFormValidator() {
    }

    public static Map<String, String> create(CreateUserRequest request) {
        Map<String, String> errors = new LinkedHashMap<>();

        String username = request.username();
        if (username == null || username.isBlank()) {
            errors.put("username", "Укажите логин.");
        } else if (username.length() < 3 || username.length() > 50) {
            errors.put("username", "Логин должен содержать от 3 до 50 символов.");
        }

        String password = request.password();
        if (password == null || password.length() < 6 || password.length() > 72) {
            errors.put("password", "Пароль должен содержать от 6 до 72 символов.");
        }

        checkProfile(request.fullName(), request.email(), errors);
        if (request.role() == null) {
            errors.put("role", "Выберите роль.");
        }
        return Map.copyOf(errors);
    }

    public static Map<String, String> update(UpdateUserRequest request) {
        Map<String, String> errors = new LinkedHashMap<>();
        checkProfile(request.fullName(), request.email(), errors);
        return Map.copyOf(errors);
    }

    private static void checkProfile(String fullName, String email, Map<String, String> errors) {
        if (fullName == null || fullName.isBlank()) {
            errors.put("fullName", "Укажите ФИО.");
        } else if (fullName.length() > 150) {
            errors.put("fullName", "ФИО должно содержать не более 150 символов.");
        }

        if (email == null || email.isBlank()) {
            errors.put("email", "Укажите адрес электронной почты.");
        } else if (email.length() > 255 || !EMAIL.matcher(email).matches()) {
            errors.put("email", "Введите корректный адрес электронной почты (до 255 символов).");
        }
    }
}
