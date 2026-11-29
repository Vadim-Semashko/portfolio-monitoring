package com.example.portfolioapi.dto.auth;

import com.example.portfolioapi.dto.user.UserRole;

import java.util.List;

public record CurrentUserResponse(
        String username,
        List<UserRole> roles
) {
}
