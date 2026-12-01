package com.example.portfolioui.view.portfolio;

import com.example.portfolioui.client.ProjectApiClient;
import com.example.portfolioui.dto.project.CreateProjectRequest;
import com.example.portfolioui.dto.project.ProjectManagerOptionResponse;
import com.example.portfolioui.ui.UiNotifications;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.textfield.TextField;

import java.util.List;
import java.util.Map;

public final class ProjectFormDialog extends Dialog {
    private final ProjectApiClient projects;
    private final UiNotifications notifications;
    private final long portfolioId;
    private final Runnable afterSave;

    private final TextField name = new TextField("Название проекта");
    private final TextArea description = new TextArea("Описание");
    private final ComboBox<ProjectManagerOptionResponse> manager = new ComboBox<>("Руководитель проекта");
    private final DatePicker startDate = new DatePicker("Начало проекта");
    private final DatePicker endDate = new DatePicker("Завершение проекта");
    private final Button save = new Button("Создать проект");

    public ProjectFormDialog(
            ProjectApiClient projects,
            UiNotifications notifications,
            long portfolioId,
            List<ProjectManagerOptionResponse> managers,
            Runnable afterSave
    ) {
        this.projects = projects;
        this.notifications = notifications;
        this.portfolioId = portfolioId;
        this.afterSave = afterSave;

        setHeaderTitle("Новый проект");
        setWidth("620px");
        setMaxWidth("calc(100vw - 32px)");
        setCloseOnEsc(true);
        setCloseOnOutsideClick(false);

        name.setRequiredIndicatorVisible(true);
        name.setMaxLength(150);
        description.setMinHeight("90px");
        manager.setItems(managers);
        manager.setItemLabelGenerator(item -> item.fullName() + " (" + item.username() + ")");
        manager.setRequiredIndicatorVisible(true);
        manager.setClearButtonVisible(true);
        startDate.setRequiredIndicatorVisible(true);
        endDate.setRequiredIndicatorVisible(true);

        name.setWidthFull();
        description.setWidthFull();
        manager.setWidthFull();
        startDate.setWidthFull();
        endDate.setWidthFull();

        FormLayout form = new FormLayout(name, description, manager, startDate, endDate);
        form.setResponsiveSteps(new FormLayout.ResponsiveStep("0", 1),
                new FormLayout.ResponsiveStep("480px", 2));
        form.setColspan(name, 2);
        form.setColspan(description, 2);
        form.setColspan(manager, 2);
        add(form);
        add(new Paragraph("Руководителем может быть только активный пользователь с ролью руководителя проекта."));

        save.getElement().getThemeList().add("primary");
        save.addClickListener(event -> submit());
        getFooter().add(new Button("Отмена", event -> close()), save);
    }

    private void submit() {
        CreateProjectRequest request = new CreateProjectRequest(
                manager.getValue() == null ? null : manager.getValue().id(),
                name.getValue().strip(),
                description.getValue().isBlank() ? null : description.getValue().strip(),
                startDate.getValue(),
                endDate.getValue()
        );

        Map<String, String> errors = ProjectFormValidator.validate(request);
        applyError(name, errors.get("name"));
        applyError(manager, errors.get("managerId"));
        applyError(startDate, errors.get("startDate"));
        applyError(endDate, errors.get("endDate"));
        if (!errors.isEmpty()) {
            return;
        }

        save.setEnabled(false);
        try {
            projects.create(portfolioId, request);
            close();
            notifications.success("Проект создан и назначен руководителю.");
            afterSave.run();
        } catch (RuntimeException exception) {
            notifications.error(exception);
        } finally {
            save.setEnabled(true);
        }
    }

    private void applyError(TextField field, String error) {
        field.setInvalid(error != null);
        if (error != null) field.setErrorMessage(error);
    }

    private void applyError(ComboBox<?> field, String error) {
        field.setInvalid(error != null);
        if (error != null) field.setErrorMessage(error);
    }

    private void applyError(DatePicker field, String error) {
        field.setInvalid(error != null);
        if (error != null) field.setErrorMessage(error);
    }
}
