package com.example.portfolioui.view.project;

import com.example.portfolioui.client.ProjectPlanApiClient;
import com.example.portfolioui.dto.plan.CreateProjectPlanRequest;
import com.example.portfolioui.dto.plan.ProjectPlanResponse;
import com.example.portfolioui.dto.plan.UpdateProjectPlanRequest;
import com.example.portfolioui.dto.project.ProjectResponse;
import com.example.portfolioui.ui.UiNotifications;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.html.Paragraph;

import java.util.Map;

public final class PlanFormDialog extends Dialog {
    private final ProjectPlanApiClient client;
    private final UiNotifications notifications;
    private final ProjectResponse project;
    private final ProjectPlanResponse existing;
    private final Runnable afterSave;

    private final DatePicker startDate = new DatePicker("Начало плана");
    private final DatePicker endDate = new DatePicker("Завершение плана");
    private final Button save = new Button("Сохранить");

    public PlanFormDialog(
            ProjectPlanApiClient client,
            UiNotifications notifications,
            ProjectResponse project,
            ProjectPlanResponse existing,
            Runnable afterSave
    ) {
        this.client = client;
        this.notifications = notifications;
        this.project = project;
        this.existing = existing;
        this.afterSave = afterSave;

        setHeaderTitle(existing == null ? "Создание плана" : "Изменение плана");
        setWidth("540px");
        setMaxWidth("calc(100vw - 32px)");
        setCloseOnOutsideClick(false);

        startDate.setRequiredIndicatorVisible(true);
        endDate.setRequiredIndicatorVisible(true);
        startDate.setWidthFull();
        endDate.setWidthFull();
        startDate.setValue(existing == null ? project.startDate() : existing.plannedStartDate());
        endDate.setValue(existing == null ? project.endDate() : existing.plannedEndDate());

        FormLayout form = new FormLayout(startDate, endDate);
        form.setResponsiveSteps(new FormLayout.ResponsiveStep("0", 1),
                new FormLayout.ResponsiveStep("420px", 2));
        add(form, new Paragraph("Бюджет рассчитывается автоматически как сумма плановых стоимостей работ."));
        if (existing != null) {
            add(new Paragraph("Новые даты должны включать все существующие работы проекта."));
        }
        save.getElement().getThemeList().add("primary");
        save.addClickListener(event -> submit());
        getFooter().add(new Button("Отмена", event -> close()), save);
    }

    private void submit() {
        Map<String, String> errors = PlanFormValidator.validate(
                startDate.getValue(), endDate.getValue(), project
        );
        applyError(startDate, errors.get("startDate"));
        applyError(endDate, errors.get("endDate"));
        if (!errors.isEmpty()) {
            return;
        }
        save.setEnabled(false);
        try {
            if (existing == null) {
                client.create(project.id(), new CreateProjectPlanRequest(startDate.getValue(), endDate.getValue()));
            } else {
                client.update(project.id(), new UpdateProjectPlanRequest(startDate.getValue(), endDate.getValue()));
            }
            close();
            notifications.success(existing == null ? "План создан." : "План обновлён.");
            afterSave.run();
        } catch (RuntimeException exception) {
            notifications.error(exception);
        } finally {
            save.setEnabled(true);
        }
    }

    private static void applyError(DatePicker field, String error) {
        field.setInvalid(error != null);
        if (error != null) {
            field.setErrorMessage(error);
        }
    }
}
