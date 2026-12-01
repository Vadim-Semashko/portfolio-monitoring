package com.example.portfolioui.dto.user;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record UpdateUserRequest(
        String fullName,
        String email
) {
}
