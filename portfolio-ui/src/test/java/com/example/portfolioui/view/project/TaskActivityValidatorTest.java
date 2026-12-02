package com.example.portfolioui.view.project;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TaskActivityValidatorTest {
    private static final LocalDate PROJECT_START = LocalDate.of(2026, 1, 1);
    private static final LocalDate TODAY = LocalDate.of(2026, 11, 30);

    @Test
    void decimalAcceptsCommaAndDotWithoutRounding() {
        assertEquals(new BigDecimal("25.50"), TaskActivityValidator.parseDecimal(" 25,50 "));
        assertEquals(new BigDecimal("1500.00"), TaskActivityValidator.parseDecimal("1500.00"));
        assertNull(TaskActivityValidator.parseDecimal("не число"));
        assertNull(TaskActivityValidator.parseDecimal("  "));
    }

    @Test
    void progressAcceptsZeroAndHundred() {
        assertTrue(TaskActivityValidator.validateProgress(
                TODAY, BigDecimal.ZERO, PROJECT_START, TODAY).isEmpty());
        assertTrue(TaskActivityValidator.validateProgress(
                TODAY, new BigDecimal("100.00"), PROJECT_START, TODAY).isEmpty());
    }

    @Test
    void progressRejectsIncorrectPercentAndExcessScale() {
        for (String input : new String[]{"-1", "100.01", "50.001"}) {
            assertTrue(TaskActivityValidator.validateProgress(
                            TODAY, new BigDecimal(input), PROJECT_START, TODAY)
                    .containsKey("completionPercent"), input);
        }
        assertTrue(TaskActivityValidator.validateProgress(
                TODAY, null, PROJECT_START, TODAY).containsKey("completionPercent"));
    }

    @Test
    void futureAndBeforeProjectDatesAreRejected() {
        assertTrue(TaskActivityValidator.validateProgress(
                TODAY.plusDays(1), BigDecimal.TEN, PROJECT_START, TODAY).containsKey("reportDate"));
        assertTrue(TaskActivityValidator.validateProgress(
                PROJECT_START.minusDays(1), BigDecimal.TEN, PROJECT_START, TODAY).containsKey("reportDate"));
        assertTrue(TaskActivityValidator.validateCost(
                TODAY.plusDays(1), BigDecimal.TEN, null, PROJECT_START, TODAY).containsKey("costDate"));
        assertTrue(TaskActivityValidator.validateCost(
                        PROJECT_START.minusDays(1), BigDecimal.TEN, null, PROJECT_START, TODAY)
                .containsKey("costDate"));
    }

    @Test
    void costsAllowZeroButRejectNegativeFractionsAndExcessiveAmounts() {
        assertTrue(TaskActivityValidator.validateCost(
                TODAY, BigDecimal.ZERO, "", PROJECT_START, TODAY).isEmpty());
        for (String input : new String[]{"-0.01", "2.999", "10000000000000"}) {
            assertTrue(TaskActivityValidator.validateCost(
                            TODAY, new BigDecimal(input), "", PROJECT_START, TODAY)
                    .containsKey("amount"), input);
        }
    }

    @Test
    void descriptionIsLimitedToTwoThousandCharacters() {
        assertTrue(TaskActivityValidator.validateCost(
                TODAY, BigDecimal.ONE, "x".repeat(2000), PROJECT_START, TODAY).isEmpty());
        assertTrue(TaskActivityValidator.validateCost(
                        TODAY, BigDecimal.ONE, "x".repeat(2001), PROJECT_START, TODAY)
                .containsKey("description"));
    }

    @Test
    void historyPeriodNeedsBothBoundsAndTheirCorrectOrder() {
        assertTrue(TaskActivityValidator.validatePeriod(null, null).isEmpty());
        assertTrue(TaskActivityValidator.validatePeriod(PROJECT_START, TODAY).isEmpty());
        assertTrue(TaskActivityValidator.validatePeriod(PROJECT_START, null).containsKey("period"));
        assertTrue(TaskActivityValidator.validatePeriod(null, TODAY).containsKey("period"));
        assertTrue(TaskActivityValidator.validatePeriod(TODAY, PROJECT_START).containsKey("period"));
    }
}
