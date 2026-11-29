package com.example.portfolioapi.dto.error;

import java.util.List;

public record ApiErrorResponse(
        String type,
        String title,
        int status,
        String detail,
        String instance,
        String code,
        List<ValidationError> errors
) {
}
