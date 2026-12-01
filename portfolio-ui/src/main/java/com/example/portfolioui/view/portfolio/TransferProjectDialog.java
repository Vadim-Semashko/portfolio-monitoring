package com.example.portfolioui.view.portfolio;

import com.example.portfolioui.client.ProjectApiClient;
import com.example.portfolioui.dto.portfolio.PortfolioResponse;
import com.example.portfolioui.dto.project.ProjectResponse;
import com.example.portfolioui.ui.UiNotifications;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Paragraph;

import java.util.List;

public final class TransferProjectDialog extends Dialog {

    private final ProjectApiClient projects;
    private final UiNotifications notifications;
    private final ProjectResponse project;
    private final Runnable afterSave;

    private final ComboBox<PortfolioResponse> target = new ComboBox<>("Целевой портфель");
    private final Button transfer = new Button("Перенести");

    public TransferProjectDialog(
            ProjectApiClient projects,
            UiNotifications notifications,
            ProjectResponse project,
            List<PortfolioResponse> targets,
            Runnable afterSave
    ) {
        this.projects = projects;
        this.notifications = notifications;
        this.project = project;
        this.afterSave = afterSave;

        setHeaderTitle("Перенос проекта «" + project.name() + "»");
        setWidth("520px");
        setMaxWidth("calc(100vw - 32px)");
        setCloseOnOutsideClick(false);

        target.setItems(targets);
        target.setItemLabelGenerator(PortfolioResponse::name);
        target.setWidthFull();
        target.setRequiredIndicatorVisible(true);
        target.setClearButtonVisible(true);
        add(target);
        add(new Paragraph(
                "Изменится только портфель. Руководитель проекта, план работ, затраты и история расчётов сохранятся."
        ));

        transfer.getElement().getThemeList().add("primary");
        transfer.addClickListener(event -> submit());
        getFooter().add(new Button("Отмена", event -> close()), transfer);
    }

    private void submit() {
        PortfolioResponse selected = target.getValue();
        if (selected == null) {
            target.setInvalid(true);
            target.setErrorMessage("Выберите другой свой портфель.");
            return;
        }
        transfer.setEnabled(false);
        try {
            projects.transfer(project.id(), selected.id());
            close();
            notifications.success("Проект перенесён в портфель «" + selected.name() + "».");
            afterSave.run();
        } catch (RuntimeException exception) {
            notifications.error(exception);
        } finally {
            transfer.setEnabled(true);
        }
    }
}
