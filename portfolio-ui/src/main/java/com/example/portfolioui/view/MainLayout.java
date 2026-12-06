package com.example.portfolioui.view;

import com.example.portfolioui.security.ApiUserPrincipal;
import com.example.portfolioui.view.admin.AdminUsersView;
import com.example.portfolioui.view.portfolio.PortfoliosView;
import com.example.portfolioui.view.project.ProjectsView;
import com.vaadin.flow.component.applayout.AppLayout;
import com.vaadin.flow.component.applayout.DrawerToggle;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.sidenav.SideNav;
import com.vaadin.flow.component.sidenav.SideNavItem;
import com.vaadin.flow.router.AfterNavigationEvent;
import com.vaadin.flow.router.AfterNavigationObserver;
import com.vaadin.flow.spring.security.AuthenticationContext;
import jakarta.annotation.security.PermitAll;

@PermitAll
public class MainLayout extends AppLayout implements AfterNavigationObserver {
    private final H2 pageTitle = new H2("Обзор");

    public MainLayout(AuthenticationContext authenticationContext) {
        ApiUserPrincipal user = authenticationContext.getAuthenticatedUser(ApiUserPrincipal.class).orElseThrow();
        setPrimarySection(Section.DRAWER);
        addClassName("app-shell");

        DrawerToggle toggle = new DrawerToggle();
        toggle.getElement().setAttribute("aria-label", "Открыть или закрыть меню");
        pageTitle.getStyle().set("margin", "0").set("font-size", "var(--lumo-font-size-l, 1.125rem)");
        addToNavbar(toggle, pageTitle);

        var logo = VaadinIcon.CHART_LINE.create();
        logo.setSize("24px");
        logo.getStyle().set("color", "var(--lumo-primary-text-color, #2563eb)");
        Span name = new Span("Мониторинг проектов");
        name.getStyle().set("font-weight", "700").set("font-size", "1rem");
        Span caption = new Span("Портфель · EVM");
        caption.getStyle().set("color", "var(--lumo-secondary-text-color, #64748b)").set("font-size", "0.8rem");
        VerticalLayout brandText = new VerticalLayout(name, caption);
        brandText.setPadding(false);
        brandText.setSpacing(false);
        Div brandMark = new Div(logo);
        brandMark.addClassName("brand-mark");
        HorizontalLayout brand = new HorizontalLayout(brandMark, brandText);
        brand.addClassName("sidebar-brand");
        brand.setWidthFull();
        brand.setAlignItems(FlexComponent.Alignment.CENTER);
        brand.getStyle().set("padding", "1.1rem 0.65rem").set("box-sizing", "border-box");

        SideNav nav = new SideNav("Рабочее пространство");
        nav.setWidthFull();
        nav.addClassName("sidebar-nav");
        nav.addItem(new SideNavItem("Обзор", MainView.class, VaadinIcon.HOME.create()));
        if (hasRole(user, "ADMIN")) {
            SideNavItem users = new SideNavItem("Пользователи", AdminUsersView.class, VaadinIcon.USERS.create());
            users.setMatchNested(true);
            nav.addItem(users);
        }
        if (hasRole(user, "PORTFOLIO_MANAGER")) {
            SideNavItem portfolios = new SideNavItem("Портфели", PortfoliosView.class, VaadinIcon.FOLDER_OPEN.create());
            portfolios.setMatchNested(true);
            nav.addItem(portfolios);
        }
        if (hasRole(user, "PORTFOLIO_MANAGER") || hasRole(user, "PROJECT_MANAGER")) {
            SideNavItem projects = new SideNavItem(hasRole(user, "PORTFOLIO_MANAGER") ? "Все проекты" : "Мои проекты",
                    ProjectsView.class, VaadinIcon.BRIEFCASE.create());
            projects.setMatchNested(true);
            nav.addItem(projects);
        }

        Span username = new Span(user.username());
        username.getStyle().set("font-weight", "600").set("overflow-wrap", "anywhere");
        Span role = new Span(roleLabel(user));
        role.getStyle().set("font-size", "0.8rem").set("color", "var(--lumo-secondary-text-color, #64748b)");
        Button logout = new Button("Выйти", VaadinIcon.SIGN_OUT.create(), event -> authenticationContext.logout());
        logout.getElement().getThemeList().add("tertiary");
        logout.setWidthFull();
        var accountIcon = VaadinIcon.USER.create();
        accountIcon.addClassName("account-icon");
        VerticalLayout identity = new VerticalLayout(username, role);
        identity.setPadding(false);
        identity.setSpacing(false);
        HorizontalLayout profile = new HorizontalLayout(accountIcon, identity);
        profile.setAlignItems(FlexComponent.Alignment.CENTER);
        profile.setWidthFull();
        VerticalLayout account = new VerticalLayout(profile, logout);
        account.addClassName("sidebar-account");
        account.setWidthFull();
        account.setSpacing(false);
        account.getStyle().set("border-top", "1px solid var(--lumo-contrast-10pct, #e2e8f0)");
        Div spacer = new Div();
        VerticalLayout drawer = new VerticalLayout(brand, nav, spacer, account);
        drawer.setSizeFull();
        drawer.addClassName("sidebar-content");
        drawer.setPadding(true);
        drawer.setSpacing(false);
        drawer.expand(spacer);
        addToDrawer(drawer);
    }

    @Override
    public void afterNavigation(AfterNavigationEvent event) {
        String path = event.getLocation().getPath();
        pageTitle.setText(switch (path) {
            case "" -> "Обзор";
            case "portfolios" -> "Портфели";
            case "projects" -> "Проекты";
            case "admin/users" -> "Пользователи";
            default -> {
                if (path.startsWith("portfolios/analytics")) yield "Портфели / Аналитика";
                if (path.startsWith("portfolios/reports")) yield "Портфели / Отчёты";
                if (path.startsWith("portfolios/")) yield "Портфели / Карточка портфеля";
                if (path.startsWith("projects/analytics")) yield "Проекты / Аналитика";
                if (path.startsWith("projects/reports")) yield "Проекты / Отчёты";
                if (path.startsWith("projects/")) yield "Проекты / Карточка проекта";
                yield "Рабочее пространство";
            }
        });
    }

    static boolean hasRole(ApiUserPrincipal user, String role) {
        return user.authorities().stream().anyMatch(a -> ("ROLE_" + role).equals(a.getAuthority()));
    }

    static String roleLabel(ApiUserPrincipal user) {
        if (hasRole(user, "ADMIN")) return "Администратор";
        if (hasRole(user, "PORTFOLIO_MANAGER")) return "Руководитель портфеля";
        if (hasRole(user, "PROJECT_MANAGER")) return "Руководитель проекта";
        return "Пользователь";
    }
}
