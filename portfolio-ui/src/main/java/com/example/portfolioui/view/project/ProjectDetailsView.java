package com.example.portfolioui.view.project;

import com.example.portfolioui.view.MainLayout;
import com.example.portfolioui.client.ProjectApiClient;
import com.example.portfolioui.client.ProjectPlanApiClient;
import com.example.portfolioui.client.TaskApiClient;
import com.example.portfolioui.client.TaskProgressApiClient;
import com.example.portfolioui.client.ActualCostApiClient;
import com.example.portfolioui.client.query.PageQuery;
import com.example.portfolioui.dto.common.PageResponse;
import com.example.portfolioui.dto.plan.ProjectPlanResponse;
import com.example.portfolioui.dto.project.ProjectResponse;
import com.example.portfolioui.dto.task.TaskResponse;
import com.example.portfolioui.security.ApiUserPrincipal;
import com.example.portfolioui.ui.UiNotifications;
import com.example.portfolioui.view.report.ProjectReportView;
import com.example.portfolioui.view.portfolio.ProjectStatusLabels;
import com.example.portfolioui.view.portfolio.PortfolioDetailsView;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.router.BeforeEvent;
import com.vaadin.flow.router.HasUrlParameter;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.spring.security.AuthenticationContext;
import jakarta.annotation.security.RolesAllowed;
import org.springframework.web.client.RestClientResponseException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Route(value = "projects/details", layout = MainLayout.class)
@PageTitle("Проект | Мониторинг портфеля проектов")
@RolesAllowed({"PORTFOLIO_MANAGER", "PROJECT_MANAGER"})
public class ProjectDetailsView extends VerticalLayout implements HasUrlParameter<Long> {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    private final ProjectApiClient projects;
    private final ProjectPlanApiClient plans;
    private final TaskApiClient tasks;
    private final TaskProgressApiClient progressClient;
    private final ActualCostApiClient costClient;
    private final UiNotifications notifications;
    private final boolean isProjectManager;

    private final H2 title = new H2("Карточка проекта");
    private final Paragraph projectInfo = new Paragraph();
    private final Paragraph projectDescription = new Paragraph();
    private final Span statusInfo = new Span();
    private final H3 planTitle = new H3("План проекта");
    private final Span planInfo = new Span();
    private final Span budgetInfo = new Span();
    private final Paragraph noPlan = new Paragraph();
    private final Button createPlan = new Button("Создать план");
    private final Button editPlan = new Button("Изменить сроки плана");
    private final Button createTask = new Button("Новая работа");

    private final Grid<TaskResponse> grid = new Grid<>(TaskResponse.class, false);
    private final TextField search = new TextField("Поиск работы");
    private final ComboBox<TaskSort> sort = new ComboBox<>("Сортировка");
    private final ComboBox<Integer> pageSize = new ComboBox<>("На странице");
    private final Span pageInfo = new Span();
    private final Button previous = new Button("Назад");
    private final Button next = new Button("Далее");

    private ProjectResponse project;
    private ProjectPlanResponse plan;
    private int pageIndex;

    public ProjectDetailsView(
            ProjectApiClient projects,
            ProjectPlanApiClient plans,
            TaskApiClient tasks,
            TaskProgressApiClient progressClient,
            ActualCostApiClient costClient,
            UiNotifications notifications,
            AuthenticationContext authenticationContext
    ) {
        this.projects = projects;
        this.plans = plans;
        this.tasks = tasks;
        this.progressClient = progressClient;
        this.costClient = costClient;
        this.notifications = notifications;
        ApiUserPrincipal principal = authenticationContext.getAuthenticatedUser(ApiUserPrincipal.class).orElseThrow();
        this.isProjectManager = principal.authorities().stream()
                .anyMatch(authority -> "ROLE_PROJECT_MANAGER".equals(authority.getAuthority()));

        setSizeFull();
        setPadding(true);
        setSpacing(true);
        title.getStyle().set("margin", "0");
        projectDescription.getStyle().set("margin", "0");
        planTitle.getStyle().set("margin-bottom", "0");
        add(buildHeader(), projectDescription, statusInfo, buildPlanSection());
        add(new H3("Работы проекта"), buildFilters());
        configureGrid();
        add(grid, buildPager());
        expand(grid);
        setUnavailable();
    }

    @Override
    public void setParameter(BeforeEvent event, Long projectId) {
        if (projectId == null || projectId <= 0) {
            event.rerouteTo(ProjectsView.class);
            return;
        }
        loadProject(projectId);
    }

    private HorizontalLayout buildHeader() {
        VerticalLayout heading = new VerticalLayout(title, projectInfo);
        heading.setPadding(false);
        heading.setSpacing(false);

        Button refresh = new Button("Обновить", event -> {
            if (project != null) loadProject(project.id());
        });
        Button analytics = new Button("Аналитика", event -> {
            if (project != null) getUI().ifPresent(ui -> ui.navigate(ProjectAnalyticsView.class, project.id()));
        });
        Button back = new Button(isProjectManager ? "К проектам" : "К портфелю", event -> navigateBack());
        Button report = new Button("Отчёты", event -> {
            if (project != null) getUI().ifPresent(ui -> ui.navigate(ProjectReportView.class, project.id()));
        });
        HorizontalLayout actions = new HorizontalLayout(refresh, analytics, report, back);
        actions.setWrap(true);
        actions.setAlignItems(FlexComponent.Alignment.CENTER);
        HorizontalLayout header = new HorizontalLayout(heading, actions);
        header.setWidthFull();
        header.expand(heading);
        header.setWrap(true);
        header.setAlignItems(FlexComponent.Alignment.CENTER);
        return header;
    }

    private VerticalLayout buildPlanSection() {
        createPlan.addClickListener(event -> openPlanDialog());
        editPlan.addClickListener(event -> openPlanDialog());
        createTask.addClickListener(event -> openTaskDialog(null));
        createPlan.getElement().getThemeList().add("primary");
        createTask.getElement().getThemeList().add("primary");
        HorizontalLayout actions = new HorizontalLayout(createPlan, editPlan, createTask);
        actions.setWrap(true);
        VerticalLayout box = new VerticalLayout(planTitle, planInfo, budgetInfo, noPlan, actions);
        box.setPadding(false);
        box.setSpacing(true);
        return box;
    }

    private HorizontalLayout buildFilters() {
        search.setPlaceholder("По названию");
        search.setClearButtonVisible(true);
        search.setMaxLength(100);
        search.setValueChangeMode(ValueChangeMode.LAZY);
        search.setValueChangeTimeout(450);
        search.setWidth("270px");
        sort.setItems(TaskSort.values());
        sort.setItemLabelGenerator(TaskSort::title);
        sort.setValue(TaskSort.START_ASC);
        sort.setWidth("240px");
        pageSize.setItems(10, 20, 50, 100);
        pageSize.setValue(20);
        pageSize.setWidth("140px");
        search.addValueChangeListener(e -> resetAndLoad());
        sort.addValueChangeListener(e -> resetAndLoad());
        pageSize.addValueChangeListener(e -> resetAndLoad());
        HorizontalLayout filters = new HorizontalLayout(search, sort, pageSize);
        filters.setWidthFull();
        filters.setAlignItems(FlexComponent.Alignment.END);
        filters.setWrap(true);
        return filters;
    }

    private void configureGrid() {
        grid.setWidthFull();
        grid.setMinHeight("320px");
        grid.addColumn(TaskResponse::name).setHeader("Работа").setAutoWidth(true);
        grid.addColumn(task -> task.description() == null || task.description().isBlank()
                ? "—" : task.description()).setHeader("Описание").setAutoWidth(true);
        grid.addColumn(task -> date(task.plannedStartDate())).setHeader("Начало").setAutoWidth(true);
        grid.addColumn(task -> date(task.plannedEndDate())).setHeader("Завершение").setAutoWidth(true);
        grid.addColumn(task -> amount(task.plannedCost())).setHeader("Плановая стоимость").setAutoWidth(true);
        grid.addComponentColumn(task -> {
            Button activity = new Button("Учёт", event -> openTaskActivity(task));
            activity.getElement().getThemeList().add("small");
            HorizontalLayout actions = new HorizontalLayout(activity);
            actions.setSpacing(true);
            if (isProjectManager) {
                Button edit = new Button("Изменить", event -> openTaskDialog(task));
                edit.setEnabled(canEdit());
                edit.getElement().getThemeList().add("small");
                actions.add(edit);
            }
            return actions;
        }).setHeader("Действия").setAutoWidth(true);
    }

    private HorizontalLayout buildPager() {
        previous.setEnabled(false);
        next.setEnabled(false);
        previous.addClickListener(event -> {
            if (pageIndex > 0) {
                pageIndex--;
                loadTasks();
            }
        });
        next.addClickListener(event -> {
            pageIndex++;
            loadTasks();
        });
        HorizontalLayout pager = new HorizontalLayout(pageInfo, previous, next);
        pager.setWidthFull();
        pager.expand(pageInfo);
        pager.setAlignItems(FlexComponent.Alignment.CENTER);
        return pager;
    }

    private void navigateBack() {
        if (project != null && !isProjectManager) {
            getUI().ifPresent(ui -> ui.navigate(PortfolioDetailsView.class, project.portfolioId()));
        } else {
            getUI().ifPresent(ui -> ui.navigate(ProjectsView.class));
        }
    }

    private boolean canEdit() {
        return project != null && ProjectEditPermissions.canEdit(isProjectManager, project.status());
    }

    private void loadProject(long projectId) {
        try {
            project = projects.get(projectId);
            title.setText(project.name());
            projectInfo.setText("Портфель: " + project.portfolioName() + " · Руководитель: " + project.managerName());
            projectDescription.setText(project.description() == null || project.description().isBlank()
                    ? "Описание проекта не указано." : project.description());
            statusInfo.setText("Статус: " + ProjectStatusLabels.label(project.status())
                    + " · Сроки проекта: " + date(project.startDate()) + " — " + date(project.endDate()));
            loadPlan();
        } catch (RuntimeException exception) {
            project = null;
            title.setText("Проект недоступен");
            projectInfo.setText("Не удалось загрузить проект или у вас нет прав на просмотр.");
            projectDescription.setText("");
            statusInfo.setText("");
            setUnavailable();
            notifications.error(exception);
        }
    }

    private void loadPlan() {
        try {
            plan = plans.get(project.id());
            planInfo.setText("Сроки плана: " + date(plan.plannedStartDate()) + " — " + date(plan.plannedEndDate()));
            budgetInfo.setText("Бюджет плана: " + amount(plan.budget()));
            noPlan.setText("");
        } catch (RestClientResponseException exception) {
            if (exception.getStatusCode().value() != 404) {
                plan = null;
                setUnavailable();
                notifications.error(exception);
                return;
            }
            plan = null;
            planInfo.setText("");
            budgetInfo.setText("");
            noPlan.setText("План пока не создан. После создания можно добавлять работы.");
        } catch (RuntimeException exception) {
            plan = null;
            setUnavailable();
            notifications.error(exception);
            return;
        }
        createPlan.setVisible(plan == null && isProjectManager);
        createPlan.setEnabled(canEdit() && plan == null);
        editPlan.setVisible(plan != null && isProjectManager);
        editPlan.setEnabled(canEdit() && plan != null);
        createTask.setVisible(isProjectManager);
        createTask.setEnabled(canEdit() && plan != null);
        pageIndex = 0;
        loadTasks();
    }

    private void setUnavailable() {
        plan = null;
        planInfo.setText("");
        budgetInfo.setText("");
        noPlan.setText("");
        createPlan.setVisible(false);
        editPlan.setVisible(false);
        createTask.setVisible(false);
        createPlan.setEnabled(false);
        editPlan.setEnabled(false);
        createTask.setEnabled(false);
        grid.setItems(List.of());
        pageInfo.setText("Нет данных");
        previous.setEnabled(false);
        next.setEnabled(false);
    }

    private void resetAndLoad() {
        pageIndex = 0;
        if (plan != null) {
            loadTasks();
        }
    }

    private void loadTasks() {
        if (plan == null) {
            grid.setItems(List.of());
            pageInfo.setText("Нет работ");
            previous.setEnabled(false);
            next.setEnabled(false);
            return;
        }
        try {
            PageResponse<TaskResponse> result = tasks.find(
                    plan.id(),
                    search.getValue().isBlank() ? null : search.getValue().strip(),
                    PageQuery.of(pageIndex, pageSize.getValue(), sort.getValue().apiSort())
            );
            if (pageIndex > 0 && pageIndex >= result.totalPages()) {
                pageIndex = Math.max(0, result.totalPages() - 1);
                loadTasks();
                return;
            }
            grid.setItems(result.content() == null ? List.of() : result.content());
            pageInfo.setText(result.totalElements() == 0
                    ? "Работы пока не добавлены"
                    : "Работ: " + result.totalElements() + " · страница " + (pageIndex + 1)
                    + " из " + result.totalPages());
            previous.setEnabled(pageIndex > 0);
            next.setEnabled(pageIndex < result.totalPages() - 1);
        } catch (RuntimeException exception) {
            grid.setItems(List.of());
            pageInfo.setText("Не удалось загрузить работы");
            previous.setEnabled(false);
            next.setEnabled(false);
            notifications.error(exception);
        }
    }

    private void openPlanDialog() {
        if (!canEdit()) return;
        new PlanFormDialog(plans, notifications, project, plan,
                () -> loadProject(project.id())).open();
    }

    private void openTaskDialog(TaskResponse existing) {
        if (!canEdit() || plan == null) return;
        new TaskFormDialog(tasks, notifications, plan, existing,
                () -> loadProject(project.id())).open();
    }

    private void openTaskActivity(TaskResponse task) {
        if (project == null || task == null) return;
        long projectId = project.id();
        new TaskActivityDialog(
                progressClient, costClient, notifications, project, task, canEdit(),
                () -> loadProject(projectId)
        ).open();
    }

    private static String date(LocalDate value) {
        return value == null ? "—" : DATE.format(value);
    }

    private static String amount(BigDecimal value) {
        return value == null ? "—" : value.toPlainString() + " ден. ед.";
    }

    enum TaskSort {
        START_ASC("Начало (сначала ранние)", "plannedStartDate,asc"),
        START_DESC("Начало (сначала поздние)", "plannedStartDate,desc"),
        NAME_ASC("Название (А–Я)", "name,asc"),
        COST_DESC("Стоимость (сначала большая)", "plannedCost,desc");
        private final String title;
        private final String apiSort;
        TaskSort(String title, String apiSort) {
            this.title = title;
            this.apiSort = apiSort;
        }
        String title() { return title; }
        String apiSort() { return apiSort; }
    }
}
