package com.example.portfolioapi.dto.error;

public record ValidationError(
        String field,
        String message
) {
}
