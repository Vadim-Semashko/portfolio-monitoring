package com.example.portfolioui.view.admin;

import com.example.portfolioui.dto.user.UserRole;

public final class UserLabels {

    private UserLabels() {
    }

    public static String role(UserRole role) {
        if (role == null) {
            return "—";
        }
        return switch (role) {
            case ADMIN -> "Администратор";
            case PORTFOLIO_MANAGER -> "Руководитель портфеля";
            case PROJECT_MANAGER -> "Руководитель проекта";
        };
    }

    public static String status(Boolean active) {
        if (active == null) {
            return "—";
        }
        return active ? "Активен" : "Заблокирован";
    }
}
