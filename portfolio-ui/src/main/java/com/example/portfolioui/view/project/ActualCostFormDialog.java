package com.example.portfolioui.view.project;

import com.example.portfolioui.client.ActualCostApiClient;
import com.example.portfolioui.dto.cost.ActualCostResponse;
import com.example.portfolioui.dto.cost.CreateActualCostRequest;
import com.example.portfolioui.dto.cost.UpdateActualCostRequest;
import com.example.portfolioui.dto.project.ProjectResponse;
import com.example.portfolioui.dto.task.TaskResponse;
import com.example.portfolioui.ui.UiNotifications;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.textfield.TextField;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

public final class ActualCostFormDialog extends Dialog {
    private final ActualCostApiClient client;
    private final UiNotifications notifications;
    private final ProjectResponse project;
    private final TaskResponse task;
    private final ActualCostResponse existing;
    private final Runnable afterSave;

    private final DatePicker costDate = new DatePicker("Дата затрат");
    private final TextField amount = new TextField("Сумма затрат");
    private final TextArea description = new TextArea("Описание");
    private final Button save = new Button("Сохранить");

    public ActualCostFormDialog(
            ActualCostApiClient client,
            UiNotifications notifications,
            ProjectResponse project,
            TaskResponse task,
            ActualCostResponse existing,
            Runnable afterSave
    ) {
        this.client = client;
        this.notifications = notifications;
        this.project = project;
        this.task = task;
        this.existing = existing;
        this.afterSave = afterSave;

        setHeaderTitle(existing == null ? "Регистрация затрат" : "Исправление затрат");
        setWidth("560px");
        setMaxWidth("calc(100vw - 32px)");
        setCloseOnOutsideClick(false);

        costDate.setRequiredIndicatorVisible(true);
        costDate.setMin(project.startDate());
        costDate.setMax(LocalDate.now());
        costDate.setValue(existing == null ? LocalDate.now() : existing.costDate());
        costDate.setWidthFull();

        amount.setRequiredIndicatorVisible(true);
        amount.setHelperText("Ден. ед., до двух знаков после запятой; допускаются точка или запятая.");
        amount.setValue(existing == null ? "0.00" : existing.amount().toPlainString());
        amount.setWidthFull();

        description.setMaxLength(2000);
        description.setMinHeight("100px");
        description.setWidthFull();
        description.setValue(existing == null || existing.description() == null ? "" : existing.description());

        FormLayout form = new FormLayout(costDate, amount, description);
        form.setResponsiveSteps(new FormLayout.ResponsiveStep("0", 1),
                new FormLayout.ResponsiveStep("420px", 2));
        form.setColspan(description, 2);
        add(new Paragraph("Работа: " + task.name()), form);
        if (existing == null) {
            add(new Paragraph("За одну дату можно добавить несколько отдельных записей затрат."));
        }

        save.getElement().getThemeList().add("primary");
        save.addClickListener(event -> submit());
        getFooter().add(new Button("Отмена", event -> close()), save);
    }

    private void submit() {
        BigDecimal value = TaskActivityValidator.parseDecimal(amount.getValue());
        Map<String, String> errors = TaskActivityValidator.validateCost(
                costDate.getValue(), value, description.getValue(), project.startDate(), LocalDate.now()
        );
        setError(costDate, errors.get("costDate"));
        setError(amount, errors.get("amount"));
        description.setInvalid(errors.containsKey("description"));
        if (errors.containsKey("description")) description.setErrorMessage(errors.get("description"));
        if (!errors.isEmpty()) return;

        save.setEnabled(false);
        try {
            String normalizedDescription = description.getValue().isBlank()
                    ? null : description.getValue().strip();
            if (existing == null) {
                client.create(task.id(), new CreateActualCostRequest(
                        costDate.getValue(), value, normalizedDescription
                ));
            } else {
                client.update(task.id(), existing.id(), new UpdateActualCostRequest(
                        costDate.getValue(), value, normalizedDescription
                ));
            }
            close();
            notifications.success(existing == null ? "Затраты добавлены." : "Затраты исправлены.");
            afterSave.run();
        } catch (RuntimeException exception) {
            notifications.error(exception);
        } finally {
            save.setEnabled(true);
        }
    }

    private static void setError(DatePicker field, String error) {
        field.setInvalid(error != null);
        if (error != null) field.setErrorMessage(error);
    }

    private static void setError(TextField field, String error) {
        field.setInvalid(error != null);
        if (error != null) field.setErrorMessage(error);
    }
}
