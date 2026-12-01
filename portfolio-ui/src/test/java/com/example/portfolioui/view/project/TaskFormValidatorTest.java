package com.example.portfolioui.view.project;

import com.example.portfolioui.dto.plan.ProjectPlanResponse;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TaskFormValidatorTest {
    private static final LocalDate START = LocalDate.of(2026, 2, 1);
    private static final LocalDate END = LocalDate.of(2026, 10, 31);
    private final ProjectPlanResponse plan = new ProjectPlanResponse(
            30L, 5L, BigDecimal.ZERO, START, END
    );

    @Test
    void validTaskAccepted() {
        assertTrue(TaskFormValidator.validate(
                "Работа", START, END, new BigDecimal("100.25"), plan
        ).isEmpty());
    }

    @Test
    void zeroCostIsAllowed() {
        assertTrue(TaskFormValidator.validate("Работа", START, END, BigDecimal.ZERO, plan).isEmpty());
    }

    @Test
    void costSupportsCommaAndDot() {
        assertEquals(new BigDecimal("1250.50"), TaskFormValidator.parseCost(" 1250,50 "));
        assertEquals(new BigDecimal("5.15"), TaskFormValidator.parseCost("5.15"));
        assertNull(TaskFormValidator.parseCost("пять"));
    }

    @Test
    void negativeExcessiveAndFractionalCostRejected() {
        for (String input : new String[]{"-1.00", "1.234", "10000000000000"}) {
            Map<String, String> errors = TaskFormValidator.validate(
                    "Работа", START, END, TaskFormValidator.parseCost(input), plan
            );
            assertTrue(errors.containsKey("cost"), input);
        }
    }

    @Test
    void datesMustFitPlanAndEndMustNotBeEarlier() {
        Map<String, String> errors = TaskFormValidator.validate(
                "Работа", START.minusDays(1), END.plusDays(1), BigDecimal.TEN, plan
        );
        assertTrue(errors.containsKey("startDate"));
        assertTrue(errors.containsKey("endDate"));
        assertTrue(TaskFormValidator.validate(
                "Работа", END, START, BigDecimal.TEN, plan
        ).containsKey("endDate"));
    }

    @Test
    void nameIsRequiredAndLimitedTo150Characters() {
        assertTrue(TaskFormValidator.validate(" ", START, END, BigDecimal.TEN, plan).containsKey("name"));
        assertTrue(TaskFormValidator.validate("A".repeat(151), START, END, BigDecimal.TEN, plan)
                .containsKey("name"));
    }
}
