package com.example.portfolioui.view.project;

import com.vaadin.flow.router.HasUrlParameter;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.RolesAllowed;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProjectRoutesTest {
    @Test
    void listAndDetailsAreVisibleToBothManagerRolesOnly() {
        String[] roles = {"PORTFOLIO_MANAGER", "PROJECT_MANAGER"};
        assertEquals("projects", ProjectsView.class.getAnnotation(Route.class).value());
        assertArrayEquals(roles, ProjectsView.class.getAnnotation(RolesAllowed.class).value());
        assertEquals("projects/details", ProjectDetailsView.class.getAnnotation(Route.class).value());
        assertArrayEquals(roles, ProjectDetailsView.class.getAnnotation(RolesAllowed.class).value());
        assertTrue(HasUrlParameter.class.isAssignableFrom(ProjectDetailsView.class));
    }
}
