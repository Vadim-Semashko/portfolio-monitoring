package com.example.portfolioui.view.report;

import com.example.portfolioui.client.PortfolioApiClient;
import com.example.portfolioui.client.ProjectApiClient;
import com.example.portfolioui.client.ReportApiClient;
import com.example.portfolioui.ui.UiNotifications;
import com.vaadin.flow.router.HasUrlParameter;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.RolesAllowed;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReportRoutesTest {
    @Test
    void projectReportAccessibleToBothManagers() throws Exception {
        assertEquals("projects/reports", ProjectReportView.class.getAnnotation(Route.class).value());
        assertArrayEquals(new String[]{"PORTFOLIO_MANAGER", "PROJECT_MANAGER"},
                ProjectReportView.class.getAnnotation(RolesAllowed.class).value());
        assertTrue(HasUrlParameter.class.isAssignableFrom(ProjectReportView.class));
        assertNotNull(ProjectReportView.class.getConstructor(
                ProjectApiClient.class, ReportApiClient.class, UiNotifications.class));
    }

    @Test
    void portfolioReportAccessibleOnlyToPortfolioManager() throws Exception {
        assertEquals("portfolios/reports", PortfolioReportView.class.getAnnotation(Route.class).value());
        assertArrayEquals(new String[]{"PORTFOLIO_MANAGER"},
                PortfolioReportView.class.getAnnotation(RolesAllowed.class).value());
        assertTrue(HasUrlParameter.class.isAssignableFrom(PortfolioReportView.class));
        assertNotNull(PortfolioReportView.class.getConstructor(
                PortfolioApiClient.class, ReportApiClient.class, UiNotifications.class));
    }
}
