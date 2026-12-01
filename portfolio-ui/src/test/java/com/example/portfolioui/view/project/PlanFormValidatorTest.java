package com.example.portfolioui.view.project;

import com.example.portfolioui.dto.project.ProjectResponse;
import com.example.portfolioui.dto.project.ProjectStatus;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlanFormValidatorTest {
    private static final LocalDate START = LocalDate.of(2026, 1, 1);
    private static final LocalDate END = LocalDate.of(2026, 12, 31);

    private final ProjectResponse project = new ProjectResponse(
            5L, 1L, "Портфель", 4L, "Руководитель", "Проект", null,
            START, END, ProjectStatus.PLANNED
    );

    @Test
    void validPlanInsideProjectAccepted() {
        assertTrue(PlanFormValidator.validate(START, END, project).isEmpty());
    }

    @Test
    void absentDatesRejected() {
        Map<String, String> errors = PlanFormValidator.validate(null, null, project);
        assertTrue(errors.containsKey("startDate"));
        assertTrue(errors.containsKey("endDate"));
    }

    @Test
    void planMustStayWithinProjectDates() {
        Map<String, String> errors = PlanFormValidator.validate(
                START.minusDays(1), END.plusDays(1), project
        );
        assertEquals(2, errors.size());
    }

    @Test
    void invertedDatesRejected() {
        Map<String, String> errors = PlanFormValidator.validate(END, START, project);
        assertTrue(errors.containsKey("endDate"));
    }
}
