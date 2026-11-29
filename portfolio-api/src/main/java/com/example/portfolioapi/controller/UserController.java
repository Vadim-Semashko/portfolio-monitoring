package com.example.portfolioapi.controller;

import com.example.portfolioapi.dto.common.PageResponse;
import com.example.portfolioapi.dto.user.ChangeUserRoleRequest;
import com.example.portfolioapi.dto.user.ChangeUserStatusRequest;
import com.example.portfolioapi.dto.user.CreateUserRequest;
import com.example.portfolioapi.dto.user.UpdateUserRequest;
import com.example.portfolioapi.dto.user.UserResponse;
import com.example.portfolioapi.dto.user.UserRole;
import com.example.portfolioapi.service.UserService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin/users")
@Validated
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse createUser(@Valid @RequestBody CreateUserRequest request) {
        return userService.createUser(request);
    }

    @GetMapping
    public PageResponse<UserResponse> getUsers(
            @RequestParam(required = false) @Size(max = 100) String search,
            @RequestParam(required = false) UserRole role,
            @RequestParam(required = false) Boolean active,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(required = false) List<String> sort
    ) {
        return userService.getUsers(search, role, active, page, size, sort);
    }

    @GetMapping("/{userId}")
    public UserResponse getUser(@PathVariable Long userId) {
        return userService.getUser(userId);
    }

    @PatchMapping("/{userId}")
    public UserResponse updateUser(
            @PathVariable Long userId,
            @Valid @RequestBody UpdateUserRequest request
    ) {
        return userService.updateUser(userId, request);
    }

    @PatchMapping("/{userId}/role")
    public UserResponse changeUserRole(
            @PathVariable Long userId,
            @Valid @RequestBody ChangeUserRoleRequest request
    ) {
        return userService.changeUserRole(userId, request);
    }

    @PatchMapping("/{userId}/status")
    public UserResponse changeUserStatus(
            @PathVariable Long userId,
            @Valid @RequestBody ChangeUserStatusRequest request
    ) {
        return userService.changeUserStatus(userId, request);
    }
}
