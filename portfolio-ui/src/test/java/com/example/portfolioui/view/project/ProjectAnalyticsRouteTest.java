package com.example.portfolioui.view.project;

import com.example.portfolioui.client.AnalyticsApiClient;
import com.example.portfolioui.client.EarnedValueApiClient;
import com.example.portfolioui.client.ForecastApiClient;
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

class ProjectAnalyticsRouteTest {
    @Test
    void routeIsAvailableOnlyToTheTwoManagementRoles() {
        assertEquals("projects/analytics", ProjectAnalyticsView.class.getAnnotation(Route.class).value());
        assertArrayEquals(new String[]{"PORTFOLIO_MANAGER", "PROJECT_MANAGER"},
                ProjectAnalyticsView.class.getAnnotation(RolesAllowed.class).value());
        assertTrue(HasUrlParameter.class.isAssignableFrom(ProjectAnalyticsView.class));
    }

    @Test
    void viewIsWiredToExistingClients() throws NoSuchMethodException {
        assertNotNull(ProjectAnalyticsView.class.getConstructor(
                ProjectApiClient.class, AnalyticsApiClient.class,
                EarnedValueApiClient.class, ForecastApiClient.class, UiNotifications.class
        ));
    }
}
