package com.example.portfolioui.view.project;

import com.example.portfolioui.client.TaskProgressApiClient;
import com.example.portfolioui.dto.progress.SaveTaskProgressRequest;
import com.example.portfolioui.dto.progress.TaskProgressResponse;
import com.example.portfolioui.dto.project.ProjectResponse;
import com.example.portfolioui.dto.task.TaskResponse;
import com.example.portfolioui.ui.UiNotifications;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.textfield.TextField;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

public final class TaskProgressFormDialog extends Dialog {
    private final TaskProgressApiClient client;
    private final UiNotifications notifications;
    private final ProjectResponse project;
    private final TaskResponse task;
    private final TaskProgressResponse existing;
    private final Runnable afterSave;

    private final DatePicker reportDate = new DatePicker("Отчётная дата");
    private final TextField completionPercent = new TextField("Выполнено, %");
    private final Button save = new Button("Сохранить");

    public TaskProgressFormDialog(
            TaskProgressApiClient client,
            UiNotifications notifications,
            ProjectResponse project,
            TaskResponse task,
            TaskProgressResponse existing,
            Runnable afterSave
    ) {
        this.client = client;
        this.notifications = notifications;
        this.project = project;
        this.task = task;
        this.existing = existing;
        this.afterSave = afterSave;

        setHeaderTitle(existing == null ? "Регистрация выполнения" : "Исправление выполнения");
        setWidth("500px");
        setMaxWidth("calc(100vw - 32px)");
        setCloseOnOutsideClick(false);

        reportDate.setRequiredIndicatorVisible(true);
        reportDate.setWidthFull();
        reportDate.setMin(project.startDate());
        reportDate.setMax(LocalDate.now());
        reportDate.setValue(existing == null ? LocalDate.now() : existing.reportDate());
        reportDate.setReadOnly(existing != null);

        completionPercent.setRequiredIndicatorVisible(true);
        completionPercent.setHelperText("От 0 до 100, до двух знаков после запятой. Допускаются запятая и точка.");
        completionPercent.setWidthFull();
        completionPercent.setValue(existing == null ? "0" : existing.completionPercent().toPlainString());

        FormLayout form = new FormLayout(reportDate, completionPercent);
        form.setResponsiveSteps(new FormLayout.ResponsiveStep("0", 1),
                new FormLayout.ResponsiveStep("380px", 2));
        add(new Paragraph("Работа: " + task.name()), form);
        if (existing != null) {
            add(new Paragraph("Запись за выбранную дату будет исправлена, а не продублирована."));
        }

        save.getElement().getThemeList().add("primary");
        save.addClickListener(event -> submit());
        getFooter().add(new Button("Отмена", event -> close()), save);
    }

    private void submit() {
        BigDecimal value = TaskActivityValidator.parseDecimal(completionPercent.getValue());
        Map<String, String> errors = TaskActivityValidator.validateProgress(
                reportDate.getValue(), value, project.startDate(), LocalDate.now()
        );
        setError(reportDate, errors.get("reportDate"));
        setError(completionPercent, errors.get("completionPercent"));
        if (!errors.isEmpty()) {
            return;
        }
        save.setEnabled(false);
        try {
            client.save(task.id(), new SaveTaskProgressRequest(reportDate.getValue(), value));
            close();
            notifications.success(existing == null ? "Выполнение сохранено." : "Выполнение исправлено.");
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
