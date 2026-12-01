package com.example.portfolioui.view.portfolio;

import com.example.portfolioui.dto.portfolio.CreatePortfolioRequest;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PortfolioFormValidatorTest {

    @Test
    void validRequestWithOptionalDescription() {
        assertTrue(PortfolioFormValidator.validate(new CreatePortfolioRequest("Портфель А", null)).isEmpty());
    }

    @Test
    void blankNameRejected() {
        assertEquals("Укажите название портфеля.",
                PortfolioFormValidator.validate(new CreatePortfolioRequest(" ", "description")).get("name"));
    }

    @Test
    void nameOver150CharactersRejected() {
        assertFalse(PortfolioFormValidator.validate(new CreatePortfolioRequest("П".repeat(151), null)).isEmpty());
    }
}
