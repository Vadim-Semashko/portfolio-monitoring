package com.example.portfolioui.view.portfolio;

import com.example.portfolioui.client.AnalyticsApiClient;
import com.example.portfolioui.client.ProjectApiClient;
import com.example.portfolioui.ui.UiNotifications;
import com.vaadin.flow.router.HasUrlParameter;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.RolesAllowed;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PortfolioAnalyticsRouteTest {
    @Test
    void portfolioAnalyticsIsRestrictedToPortfolioManagers() {
        assertEquals("portfolios/analytics", PortfolioAnalyticsView.class.getAnnotation(Route.class).value());
        assertArrayEquals(new String[]{"PORTFOLIO_MANAGER"},
                PortfolioAnalyticsView.class.getAnnotation(RolesAllowed.class).value());
        assertTrue(HasUrlParameter.class.isAssignableFrom(PortfolioAnalyticsView.class));
    }

    @Test
    void usesExistingClientsWithoutDuplicatingHttpCode() throws NoSuchMethodException {
        assertNotNull(PortfolioAnalyticsView.class.getConstructor(
                AnalyticsApiClient.class, ProjectApiClient.class, UiNotifications.class));
    }
}
