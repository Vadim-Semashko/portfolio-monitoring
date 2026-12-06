package com.example.portfolioui.view;

import com.example.portfolioui.security.ApiUserPrincipal;
import com.example.portfolioui.view.admin.AdminUsersView;
import com.example.portfolioui.view.portfolio.PortfoliosView;
import com.example.portfolioui.view.project.ProjectsView;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.spring.security.AuthenticationContext;
import jakarta.annotation.security.PermitAll;

@Route(value = "", layout = MainLayout.class)
@PageTitle("Обзор")
@PermitAll
public class MainView extends VerticalLayout {
    public MainView(AuthenticationContext authenticationContext) {
        ApiUserPrincipal user = authenticationContext.getAuthenticatedUser(ApiUserPrincipal.class).orElseThrow();
        addClassName("home-view");
        setWidthFull();
        setPadding(true);
        setSpacing(true);
        getStyle().set("max-width", "1100px").set("margin", "0 auto");

        Span eyebrow = new Span("РАБОЧЕЕ ПРОСТРАНСТВО");
        eyebrow.getStyle().set("font-size", "0.75rem").set("letter-spacing", "0.08em")
                .set("font-weight", "600").set("color", "var(--lumo-primary-text-color, #2563eb)");
        H1 title = new H1("Мониторинг портфеля проектов");
        title.getStyle().set("margin", "0").set("font-size", "clamp(1.5rem, 3vw, 2.25rem)");
        Paragraph intro = new Paragraph(MainLayout.roleLabel(user) + " · " + user.username());
        intro.getStyle().set("margin", "0").set("color", "var(--lumo-secondary-text-color, #64748b)");
        VerticalLayout welcome = new VerticalLayout(eyebrow, title, intro);
        welcome.setWidthFull();
        welcome.addClassName("welcome-panel");
        welcome.getStyle().set("padding", "1.5rem").set("box-sizing", "border-box")
                .set("border-radius", "12px").set("background", "var(--lumo-primary-color-10pct, #eff6ff)");
        add(welcome);

        H3 section = new H3("Быстрый переход");
        section.getStyle().set("margin-bottom", "0");
        Div cards = new Div();
        cards.setWidthFull();
        cards.getStyle().set("display", "grid")
                .set("grid-template-columns", "repeat(auto-fit, minmax(min(100%, 260px), 1fr))")
                .set("gap", "1rem");
        if (MainLayout.hasRole(user, "ADMIN")) {
            cards.add(card(VaadinIcon.USERS, "Пользователи", "Учётные записи, роли и права доступа.", AdminUsersView.class));
        }
        if (MainLayout.hasRole(user, "PORTFOLIO_MANAGER")) {
            cards.add(card(VaadinIcon.FOLDER_OPEN, "Портфели", "Состав портфелей и сводная аналитика.", PortfoliosView.class));
            cards.add(card(VaadinIcon.BRIEFCASE, "Все проекты", "Показатели исполнения и прогнозы по проектам.", ProjectsView.class));
        } else if (MainLayout.hasRole(user, "PROJECT_MANAGER")) {
            cards.add(card(VaadinIcon.BRIEFCASE, "Мои проекты", "Планирование работ, фактические данные и аналитика.", ProjectsView.class));
        }
        add(section, cards);
    }

    private VerticalLayout card(VaadinIcon symbol, String title, String description, Class<? extends Component> target) {
        var icon = symbol.create();
        icon.setSize("30px");
        icon.getStyle().set("color", "var(--lumo-primary-text-color, #2563eb)");
        H3 heading = new H3(title);
        heading.getStyle().set("margin", "0");
        Paragraph summary = new Paragraph(description);
        summary.getStyle().set("margin", "0").set("color", "var(--lumo-secondary-text-color, #64748b)");
        Button open = new Button("Открыть", VaadinIcon.ARROW_RIGHT.create(), event ->
                getUI().ifPresent(ui -> ui.navigate(target)));
        open.getElement().getThemeList().add("primary");
        VerticalLayout card = new VerticalLayout(icon, heading, summary, open);
        card.setWidthFull();
        card.addClassName("quick-link-card");
        card.expand(summary);
        card.getStyle().set("border", "1px solid var(--lumo-contrast-10pct, #e2e8f0)")
                .set("border-radius", "12px").set("padding", "1.25rem")
                .set("box-sizing", "border-box").set("background", "var(--lumo-base-color, white)");
        return card;
    }
}
