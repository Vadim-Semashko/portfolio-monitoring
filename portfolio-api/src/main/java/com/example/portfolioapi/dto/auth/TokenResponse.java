package com.example.portfolioapi.dto.auth;

public record TokenResponse(
        String accessToken,
        String tokenType,
        long expiresIn
) {
}
