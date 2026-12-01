package com.example.portfolioui.view;

import com.example.portfolioui.client.AuthApiClient;
import com.example.portfolioui.security.ApiUserPrincipal;
import com.example.portfolioui.ui.UiNotifications;
import com.example.portfolioui.view.admin.AdminUsersView;
import com.example.portfolioui.view.portfolio.PortfoliosView;
import com.example.portfolioui.view.project.ProjectsView;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.spring.security.AuthenticationContext;
import jakarta.annotation.security.PermitAll;
import org.springframework.security.core.GrantedAuthority;

import java.util.Set;
import java.util.stream.Collectors;

@Route("")
@PageTitle("Главная")
@PermitAll
public class MainView extends VerticalLayout {

    public MainView(
            AuthenticationContext authenticationContext,
            AuthApiClient authApiClient,
            UiNotifications notifications
    ) {
        setPadding(true);
        setSpacing(true);

        ApiUserPrincipal user = authenticationContext.getAuthenticatedUser(ApiUserPrincipal.class).orElseThrow();
        Set<String> roles = user.authorities().stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.toSet());

        add(new H1("Мониторинг портфеля проектов"));
        add(new Paragraph("Вы вошли как: " + user.username()));

        if (roles.contains("ROLE_ADMIN")) {
            add(new Paragraph("Ваша роль: администратор."));
            add(new Button("Управление пользователями", event ->
                    getUI().ifPresent(ui -> ui.navigate(AdminUsersView.class))));
        } else if (roles.contains("ROLE_PORTFOLIO_MANAGER")) {
            add(new Paragraph("Ваша роль: руководитель портфеля."));
            add(new Button("Мои портфели", event ->
                    getUI().ifPresent(ui -> ui.navigate(PortfoliosView.class))));
            add(new Button("Проекты портфелей", event ->
                    getUI().ifPresent(ui -> ui.navigate(ProjectsView.class))));
        } else if (roles.contains("ROLE_PROJECT_MANAGER")) {
            add(new Paragraph("Ваша роль: руководитель проекта."));
            add(new Button("Мои проекты", event ->
                    getUI().ifPresent(ui -> ui.navigate(ProjectsView.class))));
        }

        Button checkApi = new Button("Проверить авторизацию API", event -> {
            try {
                var response = authApiClient.getCurrentUser();
                if (response == null) {
                    notifications.error(new IllegalStateException("API returned no response"));
                    return;
                }
                notifications.success("API подтвердил пользователя: " + response.username());
            } catch (RuntimeException exception) {
                notifications.error(exception);
            }
        });

        Button logout = new Button("Выйти", event -> authenticationContext.logout());
        add(checkApi, logout);
    }
}
