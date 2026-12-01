package com.example.portfolioui.view.portfolio;

import com.vaadin.flow.router.HasUrlParameter;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.RolesAllowed;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PortfolioRoutesTest {
    @Test
    void portfolioViewsAreProtectedAndHaveStableRoutes() {
        assertEquals("portfolios", PortfoliosView.class.getAnnotation(Route.class).value());
        assertArrayEquals(new String[]{"PORTFOLIO_MANAGER"},
                PortfoliosView.class.getAnnotation(RolesAllowed.class).value());

        assertEquals("portfolios/details", PortfolioDetailsView.class.getAnnotation(Route.class).value());
        assertArrayEquals(new String[]{"PORTFOLIO_MANAGER"},
                PortfolioDetailsView.class.getAnnotation(RolesAllowed.class).value());
        assertTrue(HasUrlParameter.class.isAssignableFrom(PortfolioDetailsView.class));
    }
}
