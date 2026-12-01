package com.example.portfolioui.view.portfolio;

import com.example.portfolioui.client.PortfolioApiClient;
import com.example.portfolioui.dto.portfolio.CreatePortfolioRequest;
import com.example.portfolioui.ui.UiNotifications;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.textfield.TextField;

import java.util.Map;

public final class PortfolioFormDialog extends Dialog {

    private final PortfolioApiClient portfolios;
    private final UiNotifications notifications;
    private final Runnable afterSave;
    private final TextField name = new TextField("Название портфеля");
    private final TextArea description = new TextArea("Описание");
    private final Button save = new Button("Создать портфель");

    public PortfolioFormDialog(PortfolioApiClient portfolios, UiNotifications notifications, Runnable afterSave) {
        this.portfolios = portfolios;
        this.notifications = notifications;
        this.afterSave = afterSave;

        setHeaderTitle("Новый портфель");
        setWidth("560px");
        setMaxWidth("calc(100vw - 32px)");
        setCloseOnEsc(true);
        setCloseOnOutsideClick(false);

        name.setWidthFull();
        name.setRequiredIndicatorVisible(true);
        name.setMaxLength(150);
        description.setWidthFull();
        description.setMinHeight("120px");

        FormLayout form = new FormLayout(name, description);
        form.setResponsiveSteps(new FormLayout.ResponsiveStep("0", 1));
        add(form);

        save.getElement().getThemeList().add("primary");
        save.addClickListener(event -> submit());
        getFooter().add(new Button("Отмена", event -> close()), save);
    }

    private void submit() {
        CreatePortfolioRequest request = new CreatePortfolioRequest(
                name.getValue().strip(),
                description.getValue().isBlank() ? null : description.getValue().strip()
        );
        Map<String, String> errors = PortfolioFormValidator.validate(request);
        name.setInvalid(errors.containsKey("name"));
        name.setErrorMessage(errors.get("name"));
        if (!errors.isEmpty()) {
            return;
        }

        save.setEnabled(false);
        try {
            portfolios.create(request);
            close();
            notifications.success("Портфель создан.");
            afterSave.run();
        } catch (RuntimeException exception) {
            notifications.error(exception);
        } finally {
            save.setEnabled(true);
        }
    }
}
