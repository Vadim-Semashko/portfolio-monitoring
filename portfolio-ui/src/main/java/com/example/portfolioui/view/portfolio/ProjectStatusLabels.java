package com.example.portfolioui.view.portfolio;

import com.example.portfolioui.dto.project.ProjectStatus;
import com.vaadin.flow.component.html.Span;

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

    public static Span badge(ProjectStatus status) {
        Span badge = new Span(label(status));
        badge.getElement().getThemeList().add("badge");
        if (status == ProjectStatus.COMPLETED) badge.getElement().getThemeList().add("success");
        else if (status == ProjectStatus.CANCELLED) badge.getElement().getThemeList().add("error");
        else if (status == ProjectStatus.PLANNED) badge.getElement().getThemeList().add("contrast");
        return badge;
    }

    public static boolean canCancel(ProjectStatus status) {
        return status == ProjectStatus.PLANNED || status == ProjectStatus.IN_PROGRESS;
    }

    public static boolean canTransfer(ProjectStatus status) {
        return status != null && status != ProjectStatus.CANCELLED;
    }
}
