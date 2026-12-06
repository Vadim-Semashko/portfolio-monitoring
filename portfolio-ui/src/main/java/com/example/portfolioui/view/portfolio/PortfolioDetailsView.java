package com.example.portfolioui.view.portfolio;

import com.example.portfolioui.view.MainLayout;
import com.example.portfolioui.client.PortfolioApiClient;
import com.example.portfolioui.client.ProjectApiClient;
import com.example.portfolioui.client.query.PageQuery;
import com.example.portfolioui.dto.common.PageResponse;
import com.example.portfolioui.dto.portfolio.PortfolioResponse;
import com.example.portfolioui.dto.project.ProjectManagerOptionResponse;
import com.example.portfolioui.dto.project.ProjectResponse;
import com.example.portfolioui.dto.project.ProjectStatus;
import com.example.portfolioui.ui.UiNotifications;
import com.example.portfolioui.view.report.PortfolioReportView;
import com.example.portfolioui.view.project.ProjectDetailsView;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.confirmdialog.ConfirmDialog;
import com.vaadin.flow.component.dialog.Dialog;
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
import com.vaadin.flow.router.BeforeEvent;
import com.vaadin.flow.router.HasUrlParameter;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.RolesAllowed;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@Route(value = "portfolios/details", layout = MainLayout.class)
@PageTitle("Карточка портфеля | Мониторинг портфеля проектов")
@RolesAllowed("PORTFOLIO_MANAGER")
public class PortfolioDetailsView extends VerticalLayout implements HasUrlParameter<Long> {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    private final PortfolioApiClient portfolios;
    private final ProjectApiClient projects;
    private final UiNotifications notifications;

    private final H2 title = new H2("Портфель");
    private final Paragraph description = new Paragraph();
    private final Span managerInfo = new Span();
    private final Span loadError = new Span();
    private final Button create = new Button("Новый проект");
    private final Grid<ProjectResponse> grid = new Grid<>(ProjectResponse.class, false);
    private final TextField search = new TextField("Поиск проекта");
    private final ComboBox<ProjectManagerOptionResponse> managerFilter = new ComboBox<>("Руководитель");
    private final ComboBox<ProjectStatus> statusFilter = new ComboBox<>("Статус");
    private final ComboBox<SortOption> sort = new ComboBox<>("Сортировка");
    private final ComboBox<Integer> pageSize = new ComboBox<>("На странице");
    private final Span pageInfo = new Span();
    private final Button previous = new Button("Назад");
    private final Button next = new Button("Далее");

    private Long portfolioId;
    private int pageIndex;
    private List<ProjectManagerOptionResponse> availableManagers = List.of();

    public PortfolioDetailsView(
            PortfolioApiClient portfolios,
            ProjectApiClient projects,
            UiNotifications notifications
    ) {
        this.portfolios = portfolios;
        this.projects = projects;
        this.notifications = notifications;

        addClassName("directory-view");
        setSizeFull();
        setPadding(true);
        setSpacing(true);

        add(buildHeader(), loadError, buildFilters());
        configureGrid();
        add(grid, buildPager());
        expand(grid);
        create.setEnabled(false);
    }

    @Override
    public void setParameter(BeforeEvent event, Long parameter) {
        if (parameter == null || parameter <= 0) {
            event.rerouteTo(PortfoliosView.class);
            return;
        }
        portfolioId = parameter;
        pageIndex = 0;
        loadPortfolio();
    }

    private VerticalLayout buildHeader() {
        title.getStyle().set("margin", "0");
        description.getStyle().set("margin", "0");
        VerticalLayout heading = new VerticalLayout(title, description, managerInfo);
        heading.setPadding(false);
        heading.setSpacing(false);

        create.addClickListener(e -> openProjectForm());
        create.setIcon(VaadinIcon.PLUS.create());
        create.getElement().getThemeList().add("primary");
        Button analytics = new Button("Аналитика портфеля", event -> {
            if (portfolioId != null) getUI().ifPresent(ui ->
                    ui.navigate(PortfolioAnalyticsView.class, portfolioId));
        });
        Button refresh = new Button("Обновить", VaadinIcon.REFRESH.create(), event -> loadPortfolio());
        Button back = new Button("К портфелям", event ->
                getUI().ifPresent(ui -> ui.navigate(PortfoliosView.class)));
        Button report = new Button("Отчёты портфеля", event -> {
            if (portfolioId != null) getUI().ifPresent(ui ->
                    ui.navigate(PortfolioReportView.class, portfolioId));
        });
        HorizontalLayout actions = new HorizontalLayout(create, analytics, report, refresh, back);
        actions.setWrap(true);
        actions.setAlignItems(FlexComponent.Alignment.CENTER);

        HorizontalLayout header = new HorizontalLayout(heading, actions);
        header.setWidthFull();
        header.addClassName("directory-header");
        header.expand(heading);
        header.setWrap(true);
        header.setAlignItems(FlexComponent.Alignment.CENTER);
        return new VerticalLayout(header);
    }

    private HorizontalLayout buildFilters() {
        search.setWidth("245px");
        search.setMaxLength(100);
        search.setPrefixComponent(VaadinIcon.SEARCH.create());
        search.setPlaceholder("По названию");
        search.setClearButtonVisible(true);
        search.setValueChangeMode(ValueChangeMode.LAZY);
        search.setValueChangeTimeout(450);

        managerFilter.setWidth("230px");
        managerFilter.setItemLabelGenerator(item -> item.fullName() + " (" + item.username() + ")");
        managerFilter.setClearButtonVisible(true);

        statusFilter.setWidth("180px");
        statusFilter.setItems(ProjectStatus.values());
        statusFilter.setItemLabelGenerator(ProjectStatusLabels::label);
        statusFilter.setClearButtonVisible(true);

        sort.setItems(SortOption.values());
        sort.setItemLabelGenerator(SortOption::title);
        sort.setWidth("210px");
        sort.setValue(SortOption.START_ASC);

        pageSize.setItems(10, 20, 50, 100);
        pageSize.setWidth("145px");
        pageSize.setValue(20);

        search.addValueChangeListener(e -> resetAndLoad());
        managerFilter.addValueChangeListener(e -> resetAndLoad());
        statusFilter.addValueChangeListener(e -> resetAndLoad());
        sort.addValueChangeListener(e -> resetAndLoad());
        pageSize.addValueChangeListener(e -> resetAndLoad());

        HorizontalLayout filters = new HorizontalLayout(search, managerFilter, statusFilter, sort, pageSize);
        filters.setWidthFull();
        filters.addClassName("filter-panel");
        filters.setWrap(true);
        filters.setAlignItems(FlexComponent.Alignment.END);
        return filters;
    }

    private void configureGrid() {
        grid.setWidthFull();
        grid.addClassName("directory-grid");
        grid.setEmptyStateText("Проекты не найдены. Измените фильтры или выполните обновление.");
        grid.setMinHeight("350px");
        grid.addColumn(ProjectResponse::name).setHeader("Проект").setAutoWidth(true);
        grid.addColumn(ProjectResponse::managerName).setHeader("Руководитель").setAutoWidth(true);
        grid.addColumn(item -> formatDate(item.startDate())).setHeader("Начало").setAutoWidth(true);
        grid.addColumn(item -> formatDate(item.endDate())).setHeader("Завершение").setAutoWidth(true);
        grid.addComponentColumn(item -> ProjectStatusLabels.badge(item.status())).setHeader("Статус").setAutoWidth(true);
        grid.addComponentColumn(this::projectActions).setHeader("Действия").setAutoWidth(true);
    }

    private HorizontalLayout projectActions(ProjectResponse item) {
        Button open = new Button("Открыть", event -> getUI().ifPresent(
                ui -> ui.navigate(ProjectDetailsView.class, item.id())));
        Button transfer = new Button("Перенести", event -> openTransferDialog(item));
        transfer.setEnabled(ProjectStatusLabels.canTransfer(item.status()));
        Button cancel = new Button("Отменить", event -> confirmCancellation(item));
        cancel.setEnabled(ProjectStatusLabels.canCancel(item.status()));
        cancel.getElement().getThemeList().add("error");
        for (Button button : List.of(open, transfer, cancel)) {
            button.getElement().getThemeList().add("small");
            button.getElement().getThemeList().add("tertiary");
        }
        HorizontalLayout actions = new HorizontalLayout(open, transfer, cancel);
        actions.setPadding(false);
        actions.setSpacing(false);
        return actions;
    }

    private HorizontalLayout buildPager() {
        previous.setEnabled(false);
        next.setEnabled(false);
        previous.addClickListener(event -> {
            if (pageIndex > 0) {
                pageIndex--;
                loadProjects();
            }
        });
        next.addClickListener(event -> {
            pageIndex++;
            loadProjects();
        });
        HorizontalLayout pager = new HorizontalLayout(pageInfo, previous, next);
        pager.setWidthFull();
        pager.addClassName("directory-pager");
        pager.expand(pageInfo);
        pager.setAlignItems(FlexComponent.Alignment.CENTER);
        return pager;
    }

    private void loadPortfolio() {
        if (portfolioId == null) {
            return;
        }
        try {
            PortfolioResponse response = portfolios.get(portfolioId);
            title.setText(response.name());
            description.setText(response.description() == null || response.description().isBlank()
                    ? "Описание не указано." : response.description());
            managerInfo.setText("Руководитель: " + response.managerName());
            loadError.setText("");
            create.setEnabled(true);
            refreshManagers();
            loadProjects();
        } catch (RuntimeException exception) {
            title.setText("Портфель недоступен");
            description.setText("Не удалось загрузить портфель или у вас нет доступа к нему.");
            managerInfo.setText("");
            create.setEnabled(false);
            grid.setEmptyStateText("Не удалось загрузить портфель.");
            grid.setItems(List.of());
            pageInfo.setText("Нет данных");
            previous.setEnabled(false);
            next.setEnabled(false);
            notifications.error(exception);
        }
    }

    private void refreshManagers() {
        try {
            availableManagers = projects.availableManagers();
            managerFilter.setItems(availableManagers);
        } catch (RuntimeException exception) {
            availableManagers = List.of();
            managerFilter.setItems(List.of());
            notifications.error(exception);
        }
    }

    private void resetAndLoad() {
        pageIndex = 0;
        if (portfolioId != null) {
            loadProjects();
        }
    }

    private void loadProjects() {
        if (portfolioId == null) {
            return;
        }
        try {
            PageResponse<ProjectResponse> result = portfolios.projects(
                    portfolioId,
                    search.getValue().isBlank() ? null : search.getValue().trim(),
                    managerFilter.getValue() == null ? null : managerFilter.getValue().id(),
                    statusFilter.getValue(),
                    PageQuery.of(pageIndex, pageSize.getValue(), sort.getValue().value())
            );
            if (pageIndex > 0 && pageIndex >= result.totalPages()) {
                pageIndex = Math.max(0, result.totalPages() - 1);
                loadProjects();
                return;
            }
            grid.setEmptyStateText("Проекты не найдены. Измените фильтры или выполните обновление.");
            grid.setItems(result.content() == null ? List.of() : result.content());
            pageInfo.setText(result.totalElements() == 0
                    ? "Проекты не найдены"
                    : "Всего: " + result.totalElements() + " · страница " + (pageIndex + 1)
                    + " из " + result.totalPages());
            previous.setEnabled(pageIndex > 0);
            next.setEnabled(pageIndex < result.totalPages() - 1);
        } catch (RuntimeException exception) {
            grid.setEmptyStateText("Не удалось загрузить проекты. Попробуйте обновить данные.");
            grid.setItems(List.of());
            pageInfo.setText("Не удалось загрузить проекты");
            previous.setEnabled(false);
            next.setEnabled(false);
            notifications.error(exception);
        }
    }

    private void openProjectForm() {
        if (portfolioId == null) {
            return;
        }
        try {
            List<ProjectManagerOptionResponse> managers = projects.availableManagers();
            if (managers.isEmpty()) {
                Dialog message = new Dialog();
                message.setHeaderTitle("Нет доступных руководителей");
                message.add(new Paragraph("Сначала администратор должен создать и активировать пользователя "
                        + "с ролью руководителя проекта."));
                message.getFooter().add(new Button("Закрыть", e -> message.close()));
                message.open();
                return;
            }
            new ProjectFormDialog(projects, notifications, portfolioId, managers, this::loadProjects).open();
        } catch (RuntimeException exception) {
            notifications.error(exception);
        }
    }

    private List<PortfolioResponse> otherOwnedPortfolios() {
        List<PortfolioResponse> targets = new ArrayList<>();
        int page = 0;
        int totalPages;
        do {
            PageResponse<PortfolioResponse> result = portfolios.find(
                    null, PageQuery.of(page, 100, "name,asc")
            );
            if (result.content() != null) {
                targets.addAll(result.content().stream()
                        .filter(portfolio -> !portfolio.id().equals(portfolioId))
                        .toList());
            }
            totalPages = result.totalPages();
            page++;
        } while (page < totalPages);
        return targets;
    }

    private void openTransferDialog(ProjectResponse project) {
        try {
            List<PortfolioResponse> targets = otherOwnedPortfolios();
            if (targets.isEmpty()) {
                Dialog message = new Dialog();
                message.setHeaderTitle("Нет другого портфеля");
                message.add(new Paragraph("Создайте ещё один портфель, чтобы перенести в него проект."));
                message.getFooter().add(new Button("Закрыть", e -> message.close()));
                message.open();
                return;
            }
            new TransferProjectDialog(projects, notifications, project, targets, this::loadProjects).open();
        } catch (RuntimeException exception) {
            notifications.error(exception);
        }
    }

    private void confirmCancellation(ProjectResponse project) {
        ConfirmDialog confirm = new ConfirmDialog();
        confirm.setHeader("Отмена проекта");
        confirm.setText("Отменить проект «" + project.name() + "»? Действие необратимо: "
                + "после отмены нельзя изменять план, выполнение и затраты или запускать новые расчёты. "
                + "Сохранённая история останется доступной для чтения.");
        confirm.setConfirmText("Отменить проект");
        confirm.setConfirmButtonTheme("error primary");
        confirm.setCancelable(true);
        confirm.setCancelText("Назад");
        confirm.addConfirmListener(event -> {
            try {
                projects.cancel(project.id());
                notifications.success("Проект отменён.");
                loadProjects();
            } catch (RuntimeException exception) {
                notifications.error(exception);
            }
        });
        confirm.open();
    }

    private static String formatDate(LocalDate date) {
        return date == null ? "–" : DATE_FORMAT.format(date);
    }

    private enum SortOption {
        START_ASC("startDate,asc", "Начало: сначала ранние"),
        START_DESC("startDate,desc", "Начало: сначала поздние"),
        NAME_ASC("name,asc", "Название А–Я"),
        NAME_DESC("name,desc", "Название Я–А"),
        END_ASC("endDate,asc", "Завершение по возрастанию"),
        STATUS_ASC("status,asc", "По статусу");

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
