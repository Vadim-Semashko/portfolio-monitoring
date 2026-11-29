package com.example.portfolioapi.dto.user;

import jakarta.validation.constraints.NotNull;

public record ChangeUserStatusRequest(
        @NotNull(message = "Состояние учётной записи обязательно")
        Boolean active
) {
}
