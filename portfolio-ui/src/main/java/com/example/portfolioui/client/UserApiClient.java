package com.example.portfolioui.client;

import com.example.portfolioui.client.query.ApiQuery;
import com.example.portfolioui.client.query.PageQuery;
import com.example.portfolioui.dto.common.PageResponse;
import com.example.portfolioui.dto.user.ChangeUserRoleRequest;
import com.example.portfolioui.dto.user.ChangeUserStatusRequest;
import com.example.portfolioui.dto.user.CreateUserRequest;
import com.example.portfolioui.dto.user.UpdateUserRequest;
import com.example.portfolioui.dto.user.UserResponse;
import com.example.portfolioui.dto.user.UserRole;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;

@Component
public class UserApiClient {
    private static final ParameterizedTypeReference<PageResponse<UserResponse>> PAGE = new ParameterizedTypeReference<>() {};
    private final ApiRequest api;

    public UserApiClient(ApiRequest api) { this.api = api; }

    public PageResponse<UserResponse> find(String search, UserRole role, Boolean active, PageQuery page) {
        return api.get("/api/admin/users", PAGE, uri -> {
            ApiQuery.add(uri, "search", search);
            ApiQuery.add(uri, "role", role);
            ApiQuery.add(uri, "active", active);
            ApiQuery.page(uri, page);
        });
    }

    public UserResponse get(long userId) {
        return api.get("/api/admin/users/{userId}", UserResponse.class, null, userId);
    }

    public UserResponse create(CreateUserRequest request) {
        return api.post("/api/admin/users", request, UserResponse.class);
    }

    public UserResponse update(long userId, UpdateUserRequest request) {
        return api.patch("/api/admin/users/{userId}", request, UserResponse.class, userId);
    }

    public UserResponse changeRole(long userId, UserRole role) {
        return api.patch("/api/admin/users/{userId}/role", new ChangeUserRoleRequest(role), UserResponse.class, userId);
    }

    public UserResponse changeStatus(long userId, boolean active) {
        return api.patch("/api/admin/users/{userId}/status", new ChangeUserStatusRequest(active), UserResponse.class, userId);
    }
}
