package com.example.portfolioui.view.project;

import com.example.portfolioui.dto.project.ProjectStatus;

public final class ProjectEditPermissions {
    private ProjectEditPermissions() {
    }

    public static boolean canEdit(boolean projectManager, ProjectStatus status) {
        return projectManager && status != null && status != ProjectStatus.CANCELLED;
    }
}
