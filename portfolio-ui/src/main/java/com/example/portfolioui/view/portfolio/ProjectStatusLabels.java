package com.example.portfolioui.view.portfolio;

import com.example.portfolioui.dto.project.ProjectStatus;

public final class ProjectStatusLabels {
    private ProjectStatusLabels() {
    }

    public static String label(ProjectStatus status) {
        if (status == null) {
            return "—";
        }
        return switch (status) {
            case PLANNED -> "Запланирован";
            case IN_PROGRESS -> "Выполняется";
            case COMPLETED -> "Завершён";
            case CANCELLED -> "Отменён";
        };
    }

    public static boolean canCancel(ProjectStatus status) {
        return status == ProjectStatus.PLANNED || status == ProjectStatus.IN_PROGRESS;
    }

    public static boolean canTransfer(ProjectStatus status) {
        return status != null && status != ProjectStatus.CANCELLED;
    }
}
