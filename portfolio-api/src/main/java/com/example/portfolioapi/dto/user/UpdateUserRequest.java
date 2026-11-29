package com.example.portfolioapi.dto.user;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateUserRequest(
        @NotBlank(message = "ФИО не может быть пустым")
        @Size(max = 150, message = "ФИО не должно превышать 150 символов")
        String fullName,

        @Email(message = "Некорректный формат email")
        @Size(max = 255, message = "Email не должен превышать 255 символов")
        String email
) {
}
