package com.example.portfolioui.view.project;

import com.example.portfolioui.dto.project.ProjectStatus;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProjectEditPermissionsTest {
    @Test
    void assignedProjectManagerMayEditNonCancelledProject() {
        assertTrue(ProjectEditPermissions.canEdit(true, ProjectStatus.PLANNED));
        assertTrue(ProjectEditPermissions.canEdit(true, ProjectStatus.IN_PROGRESS));
        assertTrue(ProjectEditPermissions.canEdit(true, ProjectStatus.COMPLETED));
    }

    @Test
    void portfolioManagerCannotEditAndCancellationIsTerminal() {
        assertFalse(ProjectEditPermissions.canEdit(false, ProjectStatus.PLANNED));
        assertFalse(ProjectEditPermissions.canEdit(false, ProjectStatus.IN_PROGRESS));
        assertFalse(ProjectEditPermissions.canEdit(true, ProjectStatus.CANCELLED));
        assertFalse(ProjectEditPermissions.canEdit(true, null));
    }
}
