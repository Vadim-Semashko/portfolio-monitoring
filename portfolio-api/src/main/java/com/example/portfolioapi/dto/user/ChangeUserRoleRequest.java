package com.example.portfolioapi.dto.user;

import jakarta.validation.constraints.NotNull;

public record ChangeUserRoleRequest(
        @NotNull(message = "Роль обязательна")
        UserRole role
) {
}
