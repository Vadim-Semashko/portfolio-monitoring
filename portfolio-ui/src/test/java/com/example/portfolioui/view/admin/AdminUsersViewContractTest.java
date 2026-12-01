package com.example.portfolioui.view.admin;

import com.example.portfolioui.dto.user.UserRole;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.RolesAllowed;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

class AdminUsersViewContractTest {

    @Test
    void routeRequiresAdminRole() {
        assertEquals("admin/users", AdminUsersView.class.getAnnotation(Route.class).value());
        assertArrayEquals(new String[]{"ADMIN"},
                AdminUsersView.class.getAnnotation(RolesAllowed.class).value());
    }

    @Test
    void roleAndStatusLabelsAreHumanReadable() {
        assertEquals("Администратор", UserLabels.role(UserRole.ADMIN));
        assertEquals("Руководитель портфеля", UserLabels.role(UserRole.PORTFOLIO_MANAGER));
        assertEquals("Руководитель проекта", UserLabels.role(UserRole.PROJECT_MANAGER));
        assertEquals("Активен", UserLabels.status(true));
        assertEquals("Заблокирован", UserLabels.status(false));
    }
}
