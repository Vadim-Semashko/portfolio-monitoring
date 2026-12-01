package com.example.portfolioui.view.portfolio;

import com.example.portfolioui.dto.project.CreateProjectRequest;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProjectFormValidatorTest {

    @Test
    void validRequestAccepted() {
        CreateProjectRequest request = new CreateProjectRequest(5L, "Проект", null,
                LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31));
        assertTrue(ProjectFormValidator.validate(request).isEmpty());
    }

    @Test
    void requiredFieldsAndDateOrderValidated() {
        CreateProjectRequest request = new CreateProjectRequest(null, " ", null,
                LocalDate.of(2026, 12, 1), LocalDate.of(2026, 1, 1));
        Map<String, String> errors = ProjectFormValidator.validate(request);
        assertTrue(errors.containsKey("name"));
        assertTrue(errors.containsKey("managerId"));
        assertTrue(errors.containsKey("endDate"));
    }

    @Test
    void missingStartAndEndAreReportedIndependently() {
        CreateProjectRequest request = new CreateProjectRequest(3L, "Проект", "Описание", null, null);
        Map<String, String> errors = ProjectFormValidator.validate(request);
        assertEquals(2, errors.size());
        assertTrue(errors.containsKey("startDate"));
        assertTrue(errors.containsKey("endDate"));
    }

    @Test
    void nameLengthOver150Rejected() {
        CreateProjectRequest request = new CreateProjectRequest(3L, "x".repeat(151), null,
                LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 1));
        assertFalse(ProjectFormValidator.validate(request).isEmpty());
    }
}
