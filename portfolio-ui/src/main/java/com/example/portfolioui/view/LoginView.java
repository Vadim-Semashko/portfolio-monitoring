package com.example.portfolioui.view;

import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.login.LoginForm;
import com.vaadin.flow.component.login.LoginI18n;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

@Route(value = "login", autoLayout = false)
@PageTitle("Вход в систему")
public class LoginView extends VerticalLayout implements BeforeEnterObserver {

    private final LoginForm loginForm;

    public LoginView() {
        var logo = VaadinIcon.CHART_LINE.create();
        logo.setSize("26px");
        Div brandMark = new Div(logo);
        brandMark.addClassName("login-brand-mark");
        Span eyebrow = new Span("УПРАВЛЕНИЕ ПРОЕКТАМИ");
        eyebrow.addClassName("login-eyebrow");
        H1 title = new H1("Мониторинг портфеля проектов");
        Paragraph description = new Paragraph("Контролируйте ход выполнения работ, оценивайте отклонения и прогнозируйте результаты проектов.");
        Div features = new Div(
                feature(VaadinIcon.CHART, "Показатели освоенного объёма"),
                feature(VaadinIcon.TRENDING_UP, "Прогноз стоимости и сроков"),
                feature(VaadinIcon.FILE_TEXT_O, "Аналитика и отчёты"));
        features.addClassName("login-features");
        Div introduction = new Div(brandMark, eyebrow, title, description, features);
        introduction.addClassName("login-introduction");

        loginForm = new LoginForm();
        loginForm.setAction("login");
        loginForm.setForgotPasswordButtonVisible(false);

        LoginI18n i18n = new LoginI18n();

        LoginI18n.Form form = new LoginI18n.Form();
        form.setTitle("Вход в систему");
        form.setUsername("Логин");
        form.setPassword("Пароль");
        form.setSubmit("Войти");
        i18n.setForm(form);

        LoginI18n.ErrorMessage errorMessage = new LoginI18n.ErrorMessage();
        errorMessage.setTitle("Не удалось войти");
        errorMessage.setMessage(
                "Проверьте логин и пароль и повторите попытку. Если проблема сохраняется, обратитесь к администратору."
        );
        i18n.setErrorMessage(errorMessage);

        loginForm.setI18n(i18n);

        loginForm.addClassName("login-native-form");
        Div formPanel = new Div(loginForm);
        formPanel.addClassName("login-form-panel");
        Div content = new Div(introduction, formPanel);
        content.addClassName("login-content");
        addClassName("login-view");
        setWidthFull();
        setPadding(false);
        setSpacing(false);
        setAlignItems(FlexComponent.Alignment.CENTER);
        setJustifyContentMode(FlexComponent.JustifyContentMode.CENTER);
        add(content);
    }

    private Div feature(VaadinIcon symbol, String label) {
        var icon = symbol.create();
        icon.setSize("20px");
        icon.getElement().setAttribute("aria-hidden", "true");
        Div item = new Div(icon, new Span(label));
        item.addClassName("login-feature");
        return item;
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        if (event.getLocation().getQueryParameters().getParameters().containsKey("error")) {
            loginForm.setError(true);
        }
    }
}
