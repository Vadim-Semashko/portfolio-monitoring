package com.example.portfolioui.ui;

import com.example.portfolioui.client.ApiErrorMessages;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.spring.security.AuthenticationContext;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientResponseException;

@Component
public class UiNotifications {

    private final AuthenticationContext authenticationContext;

    public UiNotifications(AuthenticationContext authenticationContext) {
        this.authenticationContext = authenticationContext;
    }

    public void success(String message) {
        show(message, NotificationVariant.SUCCESS, 3500);
    }

    public void error(Throwable exception) {
        if (exception instanceof RestClientResponseException response
                && response.getStatusCode().value() == 401) {
            authenticationContext.logout();
            return;
        }
        show(ApiErrorMessages.userMessage(exception), NotificationVariant.ERROR, 6000);
    }

    private void show(String message, NotificationVariant variant, int durationMs) {
        Notification notification = Notification.show(message, durationMs, Notification.Position.TOP_END);
        notification.addThemeVariants(variant);
    }
}
