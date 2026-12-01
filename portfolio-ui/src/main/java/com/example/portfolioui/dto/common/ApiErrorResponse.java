package com.example.portfolioui.dto.common;

import java.util.List;

public record ApiErrorResponse(
        String type,
        String title,
        Integer status,
        String detail,
        String instance,
        String code,
        List<ValidationError> errors
) {
    public record ValidationError(String field, String message) {
    }
}
