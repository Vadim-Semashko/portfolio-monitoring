package com.example.portfolioui.view.project;

import com.example.portfolioui.client.TaskApiClient;
import com.example.portfolioui.dto.plan.ProjectPlanResponse;
import com.example.portfolioui.dto.task.CreateTaskRequest;
import com.example.portfolioui.dto.task.TaskResponse;
import com.example.portfolioui.dto.task.UpdateTaskRequest;
import com.example.portfolioui.ui.UiNotifications;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.textfield.TextField;

import java.math.BigDecimal;
import java.util.Map;

public final class TaskFormDialog extends Dialog {
    private final TaskApiClient client;
    private final UiNotifications notifications;
    private final ProjectPlanResponse plan;
    private final TaskResponse existing;
    private final Runnable afterSave;

    private final TextField name = new TextField("Название работы");
    private final TextArea description = new TextArea("Описание");
    private final DatePicker startDate = new DatePicker("Начало работы");
    private final DatePicker endDate = new DatePicker("Завершение работы");
    private final TextField cost = new TextField("Плановая стоимость");
    private final Button save = new Button("Сохранить");

    public TaskFormDialog(
            TaskApiClient client,
            UiNotifications notifications,
            ProjectPlanResponse plan,
            TaskResponse existing,
            Runnable afterSave
    ) {
        this.client = client;
        this.notifications = notifications;
        this.plan = plan;
        this.existing = existing;
        this.afterSave = afterSave;

        setHeaderTitle(existing == null ? "Новая работа" : "Изменение работы");
        setWidth("650px");
        setMaxWidth("calc(100vw - 32px)");
        setCloseOnOutsideClick(false);

        name.setRequiredIndicatorVisible(true);
        name.setMaxLength(150);
        description.setMinHeight("85px");
        startDate.setRequiredIndicatorVisible(true);
        endDate.setRequiredIndicatorVisible(true);
        cost.setRequiredIndicatorVisible(true);
        cost.setHelperText("Денежные единицы, до двух знаков после запятой. Можно использовать точку или запятую.");
        name.setWidthFull();
        description.setWidthFull();
        startDate.setWidthFull();
        endDate.setWidthFull();
        cost.setWidthFull();

        name.setValue(existing == null ? "" : existing.name());
        description.setValue(existing == null || existing.description() == null ? "" : existing.description());
        startDate.setValue(existing == null ? plan.plannedStartDate() : existing.plannedStartDate());
        endDate.setValue(existing == null ? plan.plannedEndDate() : existing.plannedEndDate());
        cost.setValue(existing == null || existing.plannedCost() == null
                ? "0.00" : existing.plannedCost().toPlainString());

        FormLayout form = new FormLayout(name, description, startDate, endDate, cost);
        form.setResponsiveSteps(new FormLayout.ResponsiveStep("0", 1),
                new FormLayout.ResponsiveStep("500px", 2));
        form.setColspan(name, 2);
        form.setColspan(description, 2);
        add(form, new Paragraph("Сроки работы должны укладываться в план. Стоимость войдёт в общий бюджет."));

        save.getElement().getThemeList().add("primary");
        save.addClickListener(event -> submit());
        getFooter().add(new Button("Отмена", event -> close()), save);
    }

    private void submit() {
        BigDecimal parsedCost = TaskFormValidator.parseCost(cost.getValue());
        Map<String, String> errors = TaskFormValidator.validate(
                name.getValue(), startDate.getValue(), endDate.getValue(), parsedCost, plan
        );
        applyError(name, errors.get("name"));
        applyError(startDate, errors.get("startDate"));
        applyError(endDate, errors.get("endDate"));
        applyError(cost, errors.get("cost"));
        if (!errors.isEmpty()) {
            return;
        }
        save.setEnabled(false);
        try {
            String normalizedName = name.getValue().strip();
            String normalizedDescription = description.getValue().isBlank()
                    ? null : description.getValue().strip();
            if (existing == null) {
                client.create(plan.id(), new CreateTaskRequest(
                        normalizedName, normalizedDescription, startDate.getValue(), endDate.getValue(), parsedCost
                ));
            } else {
                client.update(existing.id(), new UpdateTaskRequest(
                        normalizedName, normalizedDescription, startDate.getValue(), endDate.getValue(), parsedCost
                ));
            }
            close();
            notifications.success(existing == null ? "Работа добавлена." : "Работа обновлена.");
            afterSave.run();
        } catch (RuntimeException exception) {
            notifications.error(exception);
        } finally {
            save.setEnabled(true);
        }
    }

    private static void applyError(TextField field, String error) {
        field.setInvalid(error != null);
        if (error != null) {
            field.setErrorMessage(error);
        }
    }

    private static void applyError(DatePicker field, String error) {
        field.setInvalid(error != null);
        if (error != null) {
            field.setErrorMessage(error);
        }
    }
}
