package com.example.portfolioui.view.project;

import com.example.portfolioui.dto.project.ProjectResponse;
import com.example.portfolioui.view.portfolio.ProjectStatusLabels;
import com.example.portfolioui.view.report.ProjectReportView;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.tabs.Tab;
import com.vaadin.flow.component.tabs.Tabs;

public final class ProjectWorkspaceHeader extends VerticalLayout {
    public enum Section { OVERVIEW, ANALYTICS, REPORTS }

    private final H2 title = new H2("Проект");
    private final Span portfolio = new Span();
    private final HorizontalLayout metadata = new HorizontalLayout();
    private final Tab overview = new Tab("Обзор");
    private final Tab analytics = new Tab("Аналитика");
    private final Tab reports = new Tab("Отчёты");
    private final Tabs tabs = new Tabs(overview, analytics, reports);
    private final Section section;
    private ProjectResponse project;

    public ProjectWorkspaceHeader(Section section) {
        this.section = section;
        addClassName("workspace-header");
        setWidthFull();
        setPadding(false);
        setSpacing(true);
        Button back = new Button("К списку проектов", VaadinIcon.ARROW_LEFT.create(),
                event -> getUI().ifPresent(ui -> ui.navigate(ProjectsView.class)));
        back.getElement().getThemeList().add("tertiary");
        title.getStyle().set("margin", "0").set("overflow-wrap", "anywhere");
        portfolio.getStyle().set("color", "var(--lumo-secondary-text-color, #64748b)");
        metadata.setAlignItems(FlexComponent.Alignment.CENTER);
        metadata.setWrap(true);
        tabs.setWidthFull();
        tabs.getElement().setAttribute("aria-label", "Разделы проекта");
        tabs.getStyle().set("border-bottom", "1px solid var(--lumo-contrast-10pct, #e2e8f0)");
        tabs.setSelectedTab(activeTab());
        tabs.addSelectedChangeListener(event -> {
            if (project == null || !event.isFromClient() || event.getSelectedTab() == activeTab()) return;
            long id = project.id();
            getUI().ifPresent(ui -> {
                if (event.getSelectedTab() == overview) ui.navigate(ProjectDetailsView.class, id);
                else if (event.getSelectedTab() == analytics) ui.navigate(ProjectAnalyticsView.class, id);
                else if (event.getSelectedTab() == reports) ui.navigate(ProjectReportView.class, id);
            });
        });
        add(back, title, metadata, tabs);
        tabs.setVisible(false);
    }

    public void showProject(ProjectResponse project) {
        this.project = project;
        title.setText(project.name());
        portfolio.setText("Портфель: " + project.portfolioName());
        metadata.removeAll();
        metadata.add(portfolio, ProjectStatusLabels.badge(project.status()));
        tabs.setSelectedTab(activeTab());
        tabs.setVisible(true);
    }

    public void unavailable() {
        project = null;
        title.setText("Проект недоступен");
        metadata.removeAll();
        metadata.add(new Span("Проект не найден или у вас нет доступа."));
        tabs.setVisible(false);
    }

    private Tab activeTab() {
        return switch (section) {
            case OVERVIEW -> overview;
            case ANALYTICS -> analytics;
            case REPORTS -> reports;
        };
    }
}
