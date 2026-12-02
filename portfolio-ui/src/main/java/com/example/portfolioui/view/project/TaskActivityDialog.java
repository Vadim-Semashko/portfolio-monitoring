package com.example.portfolioui.view.project;

import com.example.portfolioui.client.ActualCostApiClient;
import com.example.portfolioui.client.TaskProgressApiClient;
import com.example.portfolioui.dto.project.ProjectResponse;
import com.example.portfolioui.dto.task.TaskResponse;
import com.example.portfolioui.ui.UiNotifications;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.tabs.Tab;
import com.vaadin.flow.component.tabs.Tabs;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;

public final class TaskActivityDialog extends Dialog {
    public TaskActivityDialog(
            TaskProgressApiClient progressClient,
            ActualCostApiClient costClient,
            UiNotifications notifications,
            ProjectResponse project,
            TaskResponse task,
            boolean canEdit,
            Runnable onProgressChanged
    ) {
        setHeaderTitle("Выполнение и затраты: " + task.name());
        setWidth("1050px");
        setMaxWidth("calc(100vw - 32px)");
        setCloseOnOutsideClick(false);

        Paragraph overview = new Paragraph(
                "Проект: " + project.name() + ". Ведение фактических данных по выбранной работе."
        );
        Tab progressTab = new Tab("Выполнение");
        Tab costsTab = new Tab("Фактические затраты");
        Tabs tabs = new Tabs(progressTab, costsTab);
        tabs.setWidthFull();

        TaskProgressSection progress = new TaskProgressSection(
                progressClient, project, task, notifications, canEdit, onProgressChanged
        );
        ActualCostSection costs = new ActualCostSection(
                costClient, project, task, notifications, canEdit
        );
        costs.setVisible(false);
        tabs.addSelectedChangeListener(event -> {
            boolean showProgress = event.getSelectedTab() == progressTab;
            progress.setVisible(showProgress);
            costs.setVisible(!showProgress);
            if (showProgress) progress.refresh();
            else costs.refresh();
        });

        VerticalLayout content = new VerticalLayout(overview, tabs, progress, costs);
        content.setPadding(false);
        content.setWidthFull();
        add(content);
        getFooter().add(new Button("Закрыть", event -> close()));
        progress.refresh();
    }
}
