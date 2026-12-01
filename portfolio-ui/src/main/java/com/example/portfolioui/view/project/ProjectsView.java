package com.example.portfolioui.view.project;

import com.example.portfolioui.client.ProjectApiClient;
import com.example.portfolioui.client.query.PageQuery;
import com.example.portfolioui.dto.common.PageResponse;
import com.example.portfolioui.dto.project.ProjectResponse;
import com.example.portfolioui.dto.project.ProjectStatus;
import com.example.portfolioui.ui.UiNotifications;
import com.example.portfolioui.view.MainView;
import com.example.portfolioui.view.portfolio.ProjectStatusLabels;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.RolesAllowed;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Route("projects")
@PageTitle("Проекты | Мониторинг портфеля проектов")
@RolesAllowed({"PORTFOLIO_MANAGER", "PROJECT_MANAGER"})
public class ProjectsView extends VerticalLayout {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    private final ProjectApiClient projects;
    private final UiNotifications notifications;
    private final Grid<ProjectResponse> grid = new Grid<>(ProjectResponse.class, false);
    private final TextField search = new TextField("Поиск");
    private final ComboBox<ProjectStatus> status = new ComboBox<>("Статус");
    private final ComboBox<SortOption> sort = new ComboBox<>("Сортировка");
    private final ComboBox<Integer> size = new ComboBox<>("На странице");
    private final Span pageInfo = new Span();
    private final Button previous = new Button("Назад");
    private final Button next = new Button("Далее");
    private int pageIndex;

    public ProjectsView(ProjectApiClient projects, UiNotifications notifications) {
        this.projects = projects;
        this.notifications = notifications;
        setSizeFull();
        setPadding(true);
        setSpacing(true);

        H2 title = new H2("Проекты");
        title.getStyle().set("margin", "0");
        Paragraph description = new Paragraph("Доступные вам проекты. Руководитель проекта может изменять план своих проектов.");
        description.getStyle().set("margin", "0");
        Button refresh = new Button("Обновить", event -> load());
        Button home = new Button("На главную", event -> getUI().ifPresent(ui -> ui.navigate(MainView.class)));
        HorizontalLayout actions = new HorizontalLayout(refresh, home);
        actions.setWrap(true);
        VerticalLayout heading = new VerticalLayout(title, description);
        heading.setSpacing(false);
        heading.setPadding(false);
        HorizontalLayout header = new HorizontalLayout(heading, actions);
        header.setWidthFull();
        header.setAlignItems(FlexComponent.Alignment.CENTER);
        header.expand(heading);
        header.setWrap(true);

        add(header, buildFilters());
        configureGrid();
        add(grid, buildPager());
        expand(grid);
        load();
    }

    private HorizontalLayout buildFilters() {
        search.setPlaceholder("По названию");
        search.setClearButtonVisible(true);
        search.setMaxLength(100);
        search.setValueChangeMode(ValueChangeMode.LAZY);
        search.setValueChangeTimeout(450);
        search.setWidth("270px");
        status.setItems(ProjectStatus.values());
        status.setItemLabelGenerator(ProjectStatusLabels::label);
        status.setClearButtonVisible(true);
        status.setWidth("210px");
        sort.setItems(SortOption.values());
        sort.setItemLabelGenerator(SortOption::title);
        sort.setValue(SortOption.NAME_ASC);
        sort.setWidth("220px");
        size.setItems(10, 20, 50, 100);
        size.setValue(20);
        size.setWidth("140px");
        search.addValueChangeListener(e -> resetAndLoad());
        status.addValueChangeListener(e -> resetAndLoad());
        sort.addValueChangeListener(e -> resetAndLoad());
        size.addValueChangeListener(e -> resetAndLoad());
        HorizontalLayout filters = new HorizontalLayout(search, status, sort, size);
        filters.setWidthFull();
        filters.setAlignItems(FlexComponent.Alignment.END);
        filters.setWrap(true);
        return filters;
    }

    private void configureGrid() {
        grid.setWidthFull();
        grid.setMinHeight("350px");
        grid.addColumn(ProjectResponse::name).setHeader("Проект").setAutoWidth(true);
        grid.addColumn(ProjectResponse::portfolioName).setHeader("Портфель").setAutoWidth(true);
        grid.addColumn(ProjectResponse::managerName).setHeader("Руководитель").setAutoWidth(true);
        grid.addColumn(p -> date(p.startDate())).setHeader("Начало").setAutoWidth(true);
        grid.addColumn(p -> date(p.endDate())).setHeader("Завершение").setAutoWidth(true);
        grid.addColumn(p -> ProjectStatusLabels.label(p.status())).setHeader("Статус").setAutoWidth(true);
        grid.addComponentColumn(p -> {
            Button open = new Button("Открыть", e -> getUI().ifPresent(ui ->
                    ui.navigate(ProjectDetailsView.class, p.id())));
            open.getElement().getThemeList().add("small");
            return open;
        }).setHeader("Действия").setAutoWidth(true);
    }

    private HorizontalLayout buildPager() {
        previous.setEnabled(false);
        next.setEnabled(false);
        previous.addClickListener(e -> {
            if (pageIndex > 0) {
                pageIndex--;
                load();
            }
        });
        next.addClickListener(e -> {
            pageIndex++;
            load();
        });
        HorizontalLayout pager = new HorizontalLayout(pageInfo, previous, next);
        pager.setWidthFull();
        pager.expand(pageInfo);
        pager.setAlignItems(FlexComponent.Alignment.CENTER);
        return pager;
    }

    private void resetAndLoad() {
        pageIndex = 0;
        load();
    }

    private void load() {
        try {
            PageResponse<ProjectResponse> result = projects.find(
                    search.getValue().isBlank() ? null : search.getValue().strip(),
                    null, null, status.getValue(),
                    PageQuery.of(pageIndex, size.getValue(), sort.getValue().apiSort())
            );
            if (pageIndex > 0 && pageIndex >= result.totalPages()) {
                pageIndex = Math.max(0, result.totalPages() - 1);
                load();
                return;
            }
            grid.setItems(result.content() == null ? List.of() : result.content());
            pageInfo.setText(result.totalElements() == 0
                    ? "Проекты не найдены"
                    : "Всего: " + result.totalElements() + " · страница " + (pageIndex + 1)
                    + " из " + result.totalPages());
            previous.setEnabled(pageIndex > 0);
            next.setEnabled(pageIndex < result.totalPages() - 1);
        } catch (RuntimeException exception) {
            grid.setItems(List.of());
            pageInfo.setText("Не удалось загрузить проекты");
            previous.setEnabled(false);
            next.setEnabled(false);
            notifications.error(exception);
        }
    }

    private static String date(LocalDate date) {
        return date == null ? "—" : DATE.format(date);
    }

    enum SortOption {
        NAME_ASC("Название (А–Я)", "name,asc"),
        NAME_DESC("Название (Я–А)", "name,desc"),
        START_ASC("Начало (сначала ранние)", "startDate,asc"),
        START_DESC("Начало (сначала поздние)", "startDate,desc");
        private final String title;
        private final String apiSort;
        SortOption(String title, String apiSort) {
            this.title = title;
            this.apiSort = apiSort;
        }
        String title() { return title; }
        String apiSort() { return apiSort; }
    }
}
