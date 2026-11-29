package com.example.portfolioapi.dto.user;

public record UserResponse(
        Long id,
        String username,
        String fullName,
        String email,
        UserRole role,
        boolean active
) {
}
