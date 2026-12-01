package com.example.portfolioui.dto.user;

public record CreateUserRequest(
        String username,
        String password,
        String fullName,
        String email,
        UserRole role
) {
    @Override
    public String toString() {
        return "CreateUserRequest[username=" + username + ", password=<redacted>]";
    }
}
