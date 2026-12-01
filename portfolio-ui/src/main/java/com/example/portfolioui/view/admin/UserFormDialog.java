package com.example.portfolioui.view.admin;

import com.example.portfolioui.client.UserApiClient;
import com.example.portfolioui.dto.user.CreateUserRequest;
import com.example.portfolioui.dto.user.UpdateUserRequest;
import com.example.portfolioui.dto.user.UserResponse;
import com.example.portfolioui.dto.user.UserRole;
import com.example.portfolioui.ui.UiNotifications;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.textfield.EmailField;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.component.combobox.ComboBox;

import java.util.Map;

public class UserFormDialog extends Dialog {

    private final UserApiClient client;
    private final UiNotifications notifications;
    private final UserResponse editing;
    private final Runnable afterSave;

    private final TextField username = new TextField("Логин");
    private final PasswordField password = new PasswordField("Пароль");
    private final TextField fullName = new TextField("ФИО");
    private final EmailField email = new EmailField("Электронная почта");
    private final ComboBox<UserRole> role = new ComboBox<>("Роль");
    private final Button saveButton = new Button("Сохранить");

    public UserFormDialog(
            UserApiClient client,
            UiNotifications notifications,
            UserResponse editing,
            Runnable afterSave
    ) {
        this.client = client;
        this.notifications = notifications;
        this.editing = editing;
        this.afterSave = afterSave;

        boolean create = editing == null;
        setHeaderTitle(create ? "Новый пользователь" : "Редактирование пользователя");
        setWidth("480px");
        setMaxWidth("calc(100vw - 32px)");
        setCloseOnOutsideClick(false);

        username.setRequiredIndicatorVisible(true);
        username.setMaxLength(50);
        password.setRequiredIndicatorVisible(true);
        password.setMinLength(6);
        password.setMaxLength(72);
        fullName.setRequiredIndicatorVisible(true);
        fullName.setMaxLength(150);
        email.setRequiredIndicatorVisible(true);
        email.setMaxLength(255);
        role.setRequiredIndicatorVisible(true);
        role.setItems(UserRole.values());
        role.setItemLabelGenerator(UserLabels::role);

        username.setWidthFull();
        password.setWidthFull();
        fullName.setWidthFull();
        email.setWidthFull();
        role.setWidthFull();

        FormLayout fields = new FormLayout(username, password, fullName, email, role);
        fields.setResponsiveSteps(new FormLayout.ResponsiveStep("0", 1));
        add(fields);

        if (!create) {
            username.setValue(editing.username());
            username.setReadOnly(true);
            fullName.setValue(editing.fullName());
            email.setValue(editing.email());
            password.setVisible(false);
            role.setVisible(false);
        }

        Button cancel = new Button("Отмена", event -> close());
        saveButton.addClickListener(event -> save());
        saveButton.getElement().getThemeList().add("primary");
        getFooter().add(cancel, saveButton);
    }

    private void save() {
        String name = username.getValue().trim();
        String person = fullName.getValue().trim();
        String mail = email.getValue().trim();

        if (editing == null) {
            CreateUserRequest request = new CreateUserRequest(
                    name, password.getValue(), person, mail, role.getValue()
            );
            Map<String, String> errors = UserFormValidator.create(request);
            showErrors(errors);
            if (!errors.isEmpty()) {
                return;
            }
            runSave(() -> client.create(request), "Пользователь создан.");
        } else {
            UpdateUserRequest request = new UpdateUserRequest(person, mail);
            Map<String, String> errors = UserFormValidator.update(request);
            showErrors(errors);
            if (!errors.isEmpty()) {
                return;
            }
            runSave(() -> client.update(editing.id(), request), "Данные пользователя обновлены.");
        }
    }

    private void runSave(Runnable operation, String successMessage) {
        saveButton.setEnabled(false);
        try {
            operation.run();
            close();
            notifications.success(successMessage);
            afterSave.run();
        } catch (RuntimeException exception) {
            notifications.error(exception);
        } finally {
            saveButton.setEnabled(true);
        }
    }

    private void showErrors(Map<String, String> errors) {
        showError(username, errors.get("username"));
        showError(password, errors.get("password"));
        showError(fullName, errors.get("fullName"));
        showError(email, errors.get("email"));
        showError(role, errors.get("role"));
    }

    private static void showError(TextField field, String message) {
        field.setInvalid(message != null);
        if (message != null) {
            field.setErrorMessage(message);
        }
    }

    private static void showError(PasswordField field, String message) {
        field.setInvalid(message != null);
        if (message != null) {
            field.setErrorMessage(message);
        }
    }

    private static void showError(EmailField field, String message) {
        field.setInvalid(message != null);
        if (message != null) {
            field.setErrorMessage(message);
        }
    }

    private static void showError(ComboBox<?> field, String message) {
        field.setInvalid(message != null);
        if (message != null) {
            field.setErrorMessage(message);
        }
    }
}
