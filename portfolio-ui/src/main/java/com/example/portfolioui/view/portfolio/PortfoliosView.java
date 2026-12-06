package com.example.portfolioui.view.portfolio;

import com.example.portfolioui.view.MainLayout;
import com.example.portfolioui.client.PortfolioApiClient;
import com.example.portfolioui.client.query.PageQuery;
import com.example.portfolioui.dto.common.PageResponse;
import com.example.portfolioui.dto.portfolio.PortfolioResponse;
import com.example.portfolioui.ui.UiNotifications;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.RolesAllowed;

import java.time.format.DateTimeFormatter;
import java.util.List;

@Route(value = "portfolios", layout = MainLayout.class)
@PageTitle("Портфели | Мониторинг портфеля проектов")
@RolesAllowed("PORTFOLIO_MANAGER")
public class PortfoliosView extends VerticalLayout {
    private static final DateTimeFormatter CREATED_FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    private final PortfolioApiClient portfolios;
    private final UiNotifications notifications;

    private final Grid<PortfolioResponse> grid = new Grid<>(PortfolioResponse.class, false);
    private final TextField search = new TextField("Поиск портфеля");
    private final ComboBox<SortOption> sort = new ComboBox<>("Сортировка");
    private final ComboBox<Integer> pageSize = new ComboBox<>("На странице");
    private final Span pageInfo = new Span();
    private final Button previous = new Button("Назад");
    private final Button next = new Button("Далее");
    private int pageIndex;

    public PortfoliosView(
            PortfolioApiClient portfolios,
            UiNotifications notifications
    ) {
        this.portfolios = portfolios;
        this.notifications = notifications;

        addClassName("directory-view");
        setSizeFull();
        setPadding(true);
        setSpacing(true);
        add(buildHeader(), buildFilters());
        configureGrid();
        add(grid, buildPager());
        expand(grid);
        load();
    }

    private HorizontalLayout buildHeader() {
        H2 title = new H2("Мои портфели");
        title.getStyle().set("margin", "0");
        Paragraph subtitle = new Paragraph("Портфели под вашим управлением.");
        subtitle.getStyle().set("margin", "0");
        VerticalLayout heading = new VerticalLayout(title, subtitle);
        heading.setPadding(false);
        heading.setSpacing(false);

        Button create = new Button("Новый портфель", event ->
                new PortfolioFormDialog(portfolios, notifications, () -> {
                    pageIndex = 0;
                    load();
                }).open());
        create.setIcon(VaadinIcon.PLUS.create());
        create.getElement().getThemeList().add("primary");
        Button refresh = new Button("Обновить", VaadinIcon.REFRESH.create(), event -> load());

        HorizontalLayout actions = new HorizontalLayout(create, refresh);
        actions.setWrap(true);
        actions.setAlignItems(FlexComponent.Alignment.CENTER);
        HorizontalLayout header = new HorizontalLayout(heading, actions);
        header.setWidthFull();
        header.addClassName("directory-header");
        header.expand(heading);
        header.setWrap(true);
        header.setAlignItems(FlexComponent.Alignment.CENTER);
        return header;
    }

    private HorizontalLayout buildFilters() {
        search.setPrefixComponent(VaadinIcon.SEARCH.create());
        search.setPlaceholder("По названию");
        search.setWidth("320px");
        search.setMaxLength(100);
        search.setClearButtonVisible(true);
        search.setValueChangeMode(ValueChangeMode.LAZY);
        search.setValueChangeTimeout(450);

        sort.setItems(SortOption.values());
        sort.setItemLabelGenerator(SortOption::title);
        sort.setWidth("210px");
        sort.setValue(SortOption.CREATED_DESC);

        pageSize.setItems(10, 20, 50, 100);
        pageSize.setWidth("145px");
        pageSize.setValue(20);

        search.addValueChangeListener(e -> resetAndLoad());
        sort.addValueChangeListener(e -> resetAndLoad());
        pageSize.addValueChangeListener(e -> resetAndLoad());

        HorizontalLayout filters = new HorizontalLayout(search, sort, pageSize);
        filters.setWidthFull();
        filters.addClassName("filter-panel");
        filters.setWrap(true);
        filters.setAlignItems(FlexComponent.Alignment.END);
        return filters;
    }

    private void configureGrid() {
        grid.setWidthFull();
        grid.addClassName("directory-grid");
        grid.setEmptyStateText("Портфели не найдены. Измените фильтры или выполните обновление.");
        grid.setMinHeight("350px");
        grid.addColumn(PortfolioResponse::name).setHeader("Портфель").setAutoWidth(true);
        grid.addColumn(portfolio -> portfolio.description() == null || portfolio.description().isBlank()
                        ? "–" : portfolio.description())
                .setHeader("Описание").setAutoWidth(true);
        grid.addColumn(PortfolioResponse::managerName).setHeader("Руководитель").setAutoWidth(true);
        grid.addColumn(portfolio -> portfolio.createdAt() == null
                        ? "–" : CREATED_FORMAT.format(portfolio.createdAt()))
                .setHeader("Создан").setAutoWidth(true);
        grid.addComponentColumn(portfolio -> {
            Button open = new Button("Открыть", event -> getUI().ifPresent(
                    ui -> ui.navigate(PortfolioDetailsView.class, portfolio.id())));
            open.getElement().getThemeList().add("small");
            return open;
        }).setHeader("Действия").setAutoWidth(true);
        grid.addComponentColumn(portfolio -> {
            Button analytics = new Button("Аналитика", event -> getUI().ifPresent(
                    ui -> ui.navigate(PortfolioAnalyticsView.class, portfolio.id())));
            analytics.getElement().getThemeList().add("small");
            return analytics;
        }).setHeader("Мониторинг").setAutoWidth(true);
    }

    private HorizontalLayout buildPager() {
        previous.setEnabled(false);
        next.setEnabled(false);
        previous.addClickListener(event -> {
            if (pageIndex > 0) {
                pageIndex--;
                load();
            }
        });
        next.addClickListener(event -> {
            pageIndex++;
            load();
        });
        HorizontalLayout pager = new HorizontalLayout(pageInfo, previous, next);
        pager.setWidthFull();
        pager.addClassName("directory-pager");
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
            PageResponse<PortfolioResponse> result = portfolios.find(
                    search.getValue().isBlank() ? null : search.getValue().trim(),
                    PageQuery.of(pageIndex, pageSize.getValue(), sort.getValue().value())
            );
            if (pageIndex > 0 && pageIndex >= result.totalPages()) {
                pageIndex = Math.max(0, result.totalPages() - 1);
                load();
                return;
            }
            grid.setEmptyStateText("Портфели не найдены. Измените фильтры или выполните обновление.");
            grid.setItems(result.content() == null ? List.of() : result.content());
            pageInfo.setText(result.totalElements() == 0
                    ? "Портфели не найдены"
                    : "Всего: " + result.totalElements() + " · страница " + (pageIndex + 1)
                    + " из " + result.totalPages());
            previous.setEnabled(pageIndex > 0);
            next.setEnabled(pageIndex < result.totalPages() - 1);
        } catch (RuntimeException exception) {
            grid.setEmptyStateText("Не удалось загрузить портфели. Попробуйте обновить данные.");
            grid.setItems(List.of());
            pageInfo.setText("Не удалось загрузить портфели");
            previous.setEnabled(false);
            next.setEnabled(false);
            notifications.error(exception);
        }
    }

    private enum SortOption {
        CREATED_DESC("createdAt,desc", "Сначала новые"),
        CREATED_ASC("createdAt,asc", "Сначала старые"),
        NAME_ASC("name,asc", "Название А–Я"),
        NAME_DESC("name,desc", "Название Я–А");

        private final String value;
        private final String title;

        SortOption(String value, String title) {
            this.value = value;
            this.title = title;
        }

        String value() {
            return value;
        }

        String title() {
            return title;
        }
    }
}
