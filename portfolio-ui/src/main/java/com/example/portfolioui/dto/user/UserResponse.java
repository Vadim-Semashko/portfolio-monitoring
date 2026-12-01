package com.example.portfolioui.dto.user;

public record UserResponse(
        Long id,
        String username,
        String fullName,
        String email,
        UserRole role,
        Boolean active
) {
}
