package com.example.portfolioui.view.admin;

import com.example.portfolioui.dto.user.CreateUserRequest;
import com.example.portfolioui.dto.user.UpdateUserRequest;
import com.example.portfolioui.dto.user.UserRole;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UserFormValidatorTest {

    @Test
    void validCreateRequestPassesValidation() {
        var request = new CreateUserRequest(
                "project.manager", "secret123", "Иван Иванов", "ivan@example.com",
                UserRole.PROJECT_MANAGER
        );
        assertTrue(UserFormValidator.create(request).isEmpty());
    }

    @Test
    void createRequiresUsernamePasswordFullNameEmailAndRole() {
        var request = new CreateUserRequest("", "short", " ", "invalid-email", null);
        var errors = UserFormValidator.create(request);

        assertEquals(5, errors.size());
        assertTrue(errors.containsKey("username"));
        assertTrue(errors.containsKey("password"));
        assertTrue(errors.containsKey("fullName"));
        assertTrue(errors.containsKey("email"));
        assertTrue(errors.containsKey("role"));
    }

    @Test
    void createRejectsOverlongFields() {
        var request = new CreateUserRequest(
                "a".repeat(51), "x".repeat(73), "Ф".repeat(151),
                "x".repeat(251) + "@a.ru", UserRole.ADMIN
        );
        var errors = UserFormValidator.create(request);
        assertEquals(4, errors.size());
    }

    @Test
    void updateDoesNotRequireUsernamePasswordOrRole() {
        assertTrue(UserFormValidator.update(
                new UpdateUserRequest("Новое ФИО", "new@example.com")
        ).isEmpty());
    }

    @Test
    void updateRejectsInvalidEmailAndBlankName() {
        var errors = UserFormValidator.update(new UpdateUserRequest("  ", "wrong"));
        assertTrue(errors.containsKey("fullName"));
        assertTrue(errors.containsKey("email"));
    }

    @Test
    void emailRejectsWhitespaceAndAcceptsSubdomains() {
        assertFalse(UserFormValidator.update(
                new UpdateUserRequest("Новый", "some body@example.com")
        ).isEmpty());
        assertTrue(UserFormValidator.update(
                new UpdateUserRequest("Новый", "user@team.example.org")
        ).isEmpty());
    }
}
