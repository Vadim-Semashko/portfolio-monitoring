package com.example.portfolioui.view.portfolio;

import com.example.portfolioui.view.MainLayout;
import com.example.portfolioui.client.AnalyticsApiClient;
import com.example.portfolioui.client.ProjectApiClient;
import com.example.portfolioui.client.query.PageQuery;
import com.example.portfolioui.client.query.PortfolioAnalyticsQuery;
import com.example.portfolioui.dto.analytics.PortfolioAnalyticsResponse;
import com.example.portfolioui.dto.analytics.PortfolioAnalyticsSummaryResponse;
import com.example.portfolioui.dto.analytics.PortfolioEvmSummaryResponse;
import com.example.portfolioui.dto.analytics.PortfolioForecastSummaryResponse;
import com.example.portfolioui.dto.analytics.ProjectAnalyticsResponse;
import com.example.portfolioui.dto.common.PageResponse;
import com.example.portfolioui.dto.project.ProjectManagerOptionResponse;
import com.example.portfolioui.dto.project.ProjectStatus;
import com.example.portfolioui.ui.UiNotifications;
import com.example.portfolioui.view.report.PortfolioReportView;
import com.example.portfolioui.view.project.AnalyticsUiLabels;
import com.example.portfolioui.view.project.AnalyticsDashboard;
import com.example.portfolioui.view.project.AnalyticsChartSvg;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.icon.VaadinIcon;
import java.math.BigDecimal;
import java.util.ArrayList;
import com.example.portfolioui.view.project.ProjectAnalyticsView;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H2;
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
import jakarta.annotation.security.RolesAllowed;

import java.time.LocalDate;
import java.util.List;

@Route(value = "portfolios/analytics", layout = MainLayout.class)
@PageTitle("Сводная аналитика портфеля | Мониторинг портфеля проектов")
@RolesAllowed("PORTFOLIO_MANAGER")
public class PortfolioAnalyticsView extends VerticalLayout implements HasUrlParameter<Long> {
    private final AnalyticsApiClient analytics;
    private final ProjectApiClient projects;
    private final UiNotifications notifications;

    private final H2 title = new H2("Сводная аналитика портфеля");
    private final Span managerInfo = new Span();
    private final DatePicker reportDate = new DatePicker("Отчётная дата");
    private final Button refresh = new Button("Показать аналитику");
    private final Span dateError = new Span();
    private final TextField search = new TextField("Поиск проекта");
    private final ComboBox<ProjectManagerOptionResponse> managerFilter = new ComboBox<>("Руководитель проекта");
    private final ComboBox<ProjectStatus> statusFilter = new ComboBox<>("Статус");
    private final Checkbox problematicOnly = new Checkbox("Только проблемные");
    private final ComboBox<SortOption> sort = new ComboBox<>("Сортировка");
    private final ComboBox<Integer> pageSize = new ComboBox<>("На странице");
    private final Span counts = new Span();
    private final VerticalLayout totals = new VerticalLayout();
    private final Div comparison = new Div();
    private final Grid<ProjectAnalyticsResponse> grid = new Grid<>(ProjectAnalyticsResponse.class, false);
    private final Span pageInfo = new Span();
    private final Button previous = new Button("Назад");
    private final Button next = new Button("Далее");

    private Long portfolioId;
    private int pageIndex;

    public PortfolioAnalyticsView(
            AnalyticsApiClient analytics,
            ProjectApiClient projects,
            UiNotifications notifications
    ) {
        this.analytics = analytics;
        this.projects = projects;
        this.notifications = notifications;

        setWidthFull();
        setPadding(true);
        setSpacing(true);
        title.getStyle().set("margin", "0");
        dateError.getStyle().set("color", "var(--lumo-error-text-color)");

        reportDate.setWidth("185px");
        reportDate.setValue(LocalDate.now());
        reportDate.setMax(LocalDate.now());
        refresh.getElement().getThemeList().add("primary");
        refresh.addClickListener(event -> { pageIndex = 0; load(); });

        totals.setPadding(false);
        totals.setSpacing(true);
        totals.setWidthFull();
        grid.setWidthFull();
        grid.setHeight("440px");
        comparison.setWidthFull();
        comparison.getStyle().set("display", "flex").set("flex-direction", "column").set("gap", "0.75rem");
        managerInfo.getStyle().set("color", "var(--lumo-secondary-text-color)");
        counts.getStyle().set("color", "var(--lumo-secondary-text-color)");
        refresh.setIcon(VaadinIcon.REFRESH.create());
        configureGrid();
        configureFilters();

        add(buildHeader(),
                AnalyticsDashboard.section("Параметры анализа", buildDateRow(), dateError, buildFilters(),
                        AnalyticsDashboard.muted("Используются сохранённые расчёты на выбранную дату. Просмотр не запускает перерасчёт.")),
                counts, totals,
                AnalyticsDashboard.section("Проекты портфеля", grid, buildPager(), comparison));
        clearData("Выберите портфель для просмотра аналитики.");
    }

    @Override
    public void setParameter(BeforeEvent event, Long parameter) {
        if (parameter == null || parameter <= 0) {
            event.rerouteTo(PortfoliosView.class);
            return;
        }
        portfolioId = parameter;
        pageIndex = 0;
        loadManagers();
        load();
    }

    private HorizontalLayout buildHeader() {
        VerticalLayout heading = new VerticalLayout(title, managerInfo);
        heading.setPadding(false);
        heading.setSpacing(false);
        Button back = new Button("К портфелю", event -> {
            if (portfolioId != null) getUI().ifPresent(ui ->
                    ui.navigate(PortfolioDetailsView.class, portfolioId));
        });
        Button reportsButton = new Button("Отчёты", event -> {
            if (portfolioId != null) getUI().ifPresent(ui ->
                    ui.navigate(PortfolioReportView.class, portfolioId));
        });
        HorizontalLayout actions = new HorizontalLayout(back, reportsButton);
        actions.setWrap(true);
        HorizontalLayout header = new HorizontalLayout(heading, actions);
        header.setWidthFull();
        header.expand(heading);
        header.setWrap(true);
        header.setAlignItems(FlexComponent.Alignment.CENTER);
        return header;
    }

    private HorizontalLayout buildDateRow() {
        HorizontalLayout row = new HorizontalLayout(reportDate, refresh);
        row.setAlignItems(FlexComponent.Alignment.END);
        row.setWrap(true);
        return row;
    }

    private void configureFilters() {
        search.setWidth("230px");
        search.setMaxLength(100);
        search.setPlaceholder("По названию");
        search.setClearButtonVisible(true);
        search.setValueChangeMode(ValueChangeMode.LAZY);
        search.setValueChangeTimeout(450);

        managerFilter.setWidth("240px");
        managerFilter.setItemLabelGenerator(manager ->
                manager.fullName() + " (" + manager.username() + ")");
        managerFilter.setClearButtonVisible(true);

        statusFilter.setWidth("170px");
        statusFilter.setItems(ProjectStatus.values());
        statusFilter.setItemLabelGenerator(ProjectStatusLabels::label);
        statusFilter.setClearButtonVisible(true);

        sort.setWidth("210px");
        sort.setItems(SortOption.values());
        sort.setItemLabelGenerator(SortOption::label);
        sort.setValue(SortOption.NAME_ASC);

        pageSize.setWidth("125px");
        pageSize.setItems(10, 20, 50, 100);
        pageSize.setValue(20);

        search.addValueChangeListener(event -> resetAndLoad());
        managerFilter.addValueChangeListener(event -> resetAndLoad());
        statusFilter.addValueChangeListener(event -> resetAndLoad());
        problematicOnly.addValueChangeListener(event -> resetAndLoad());
        sort.addValueChangeListener(event -> resetAndLoad());
        pageSize.addValueChangeListener(event -> resetAndLoad());
    }

    private HorizontalLayout buildFilters() {
        HorizontalLayout row = new HorizontalLayout(
                search, managerFilter, statusFilter, problematicOnly, sort, pageSize);
        row.setWidthFull();
        row.setWrap(true);
        row.setAlignItems(FlexComponent.Alignment.END);
        return row;
    }

    private void loadManagers() {
        try {
            managerFilter.setItems(projects.availableManagers());
        } catch (RuntimeException error) {
            managerFilter.setItems(List.of());
            notifications.error(error);
        }
    }

    private void resetAndLoad() {
        pageIndex = 0;
        if (portfolioId != null) load();
    }

    private void load() {
        if (portfolioId == null) return;
        LocalDate date = reportDate.getValue();
        if (date == null || date.isAfter(LocalDate.now())) {
            dateError.setText("Укажите отчётную дату не позднее текущей.");
            return;
        }
        dateError.setText("");
        try {
            PortfolioAnalyticsResponse response = analytics.portfolio(
                    portfolioId,
                    new PortfolioAnalyticsQuery(
                            date,
                            search.getValue().isBlank() ? null : search.getValue().trim(),
                            managerFilter.getValue() == null ? null : managerFilter.getValue().id(),
                            statusFilter.getValue(),
                            problematicOnly.getValue(),
                            PageQuery.of(pageIndex, pageSize.getValue(), sort.getValue().value())
                    )
            );
            if (response == null || response.portfolio() == null || response.projects() == null) {
                throw new IllegalStateException("API вернул неполный ответ аналитики портфеля");
            }

            PageResponse<ProjectAnalyticsResponse> result = response.projects();
            if (pageIndex > 0 && pageIndex >= result.totalPages()) {
                pageIndex = Math.max(0, result.totalPages() - 1);
                load();
                return;
            }

            title.setText("Аналитика: " + response.portfolio().name());
            managerInfo.setText("Руководитель: " + response.portfolio().managerName()
                    + " · на дату " + AnalyticsUiLabels.date(response.reportDate()));
            renderSummary(response.summary());
            List<ProjectAnalyticsResponse> rows = result.content() == null ? List.of() : result.content();
            grid.setItems(rows);
            renderComparison(rows);
            pageInfo.setText(result.totalElements() == 0
                    ? "Проекты по выбранным фильтрам не найдены"
                    : "Всего: " + result.totalElements() + " · страница " + (pageIndex + 1)
                    + " из " + result.totalPages());
            previous.setEnabled(pageIndex > 0);
            next.setEnabled(pageIndex < result.totalPages() - 1);
        } catch (RuntimeException error) {
            clearData("Не удалось загрузить сводную аналитику портфеля.");
            notifications.error(error);
        }
    }

    private void renderSummary(PortfolioAnalyticsSummaryResponse summary) {
        totals.removeAll();
        if (summary == null) {
            counts.setText("Сводка недоступна");
            return;
        }
        counts.setText("Сводка по всем проектам, соответствующим фильтрам · не только по текущей странице");
        totals.add(AnalyticsDashboard.section("Состояние портфеля",
                AnalyticsDashboard.grid("170px",
                        AnalyticsDashboard.metric("Проекты", count(summary.totalProjects()), "По выбранным фильтрам", null, null),
                        AnalyticsDashboard.metric("С расчётом EVM", count(summary.projectsWithEvm()),
                                "Без EVM: " + count(summary.projectsWithoutEvm()), null, null),
                        AnalyticsDashboard.metric("Проблемные", count(summary.problematicProjects()),
                                "По оценке серверного приложения", null,
                                summary.problematicProjects() != null && summary.problematicProjects() > 0
                                        ? "var(--lumo-error-text-color)" : null),
                        AnalyticsDashboard.metric("С прогнозом", count(summary.projectsWithForecast()),
                                "EVM без прогноза: " + count(summary.projectsWithEvmWithoutForecast()), null, null)),
                AnalyticsDashboard.muted("Состав портфеля и статусы проектов – текущие; расчёты – на указанную дату.")));

        PortfolioEvmSummaryResponse value = summary.evm();
        if (value == null) {
            totals.add(AnalyticsDashboard.section("Сводные показатели EVM",
                    AnalyticsDashboard.muted("На выбранную дату нет сохранённых расчётов у подходящих проектов.")));
        } else {
            totals.add(AnalyticsDashboard.section("Сводные показатели EVM",
                    AnalyticsDashboard.grid("185px",
                            moneyMetric("Бюджет · BAC", value.bac(), "Сумма сохранённых бюджетов"),
                            moneyMetric("План · PV", value.pv(), "Стоимость запланированных работ"),
                            moneyMetric("Освоено · EV", value.ev(), "Плановая стоимость выполненных работ"),
                            moneyMetric("Затраты · AC", value.ac(), "Фактические затраты"),
                            deviationMetric("Отклонение стоимости · CV", value.cv(), "EV − AC", "Экономия", "Перерасход"),
                            deviationMetric("Отклонение от графика · SV", value.sv(), "EV − PV", "Опережение", "Отставание"),
                            indexMetric("Индекс затрат · CPI", value.cpi(), "Σ EV / Σ AC"),
                            indexMetric("Индекс сроков · SPI", value.spi(), "Σ EV / Σ PV")),
                    AnalyticsDashboard.grid("320px",
                            AnalyticsDashboard.section("Объёмы работ и затраты",
                                    AnalyticsDashboard.chart(AnalyticsChartSvg.bars(List.of(
                                                    new AnalyticsChartSvg.Bar("PV", value.pv(), AnalyticsChartSvg.PLAN),
                                                    new AnalyticsChartSvg.Bar("EV", value.ev(), AnalyticsChartSvg.EARNED),
                                                    new AnalyticsChartSvg.Bar("AC", value.ac(), AnalyticsChartSvg.ACTUAL))),
                                            "Сводные PV, EV, AC")),
                            AnalyticsDashboard.section("Отклонения",
                                    AnalyticsDashboard.chart(AnalyticsChartSvg.bars(List.of(
                                                    new AnalyticsChartSvg.Bar("CV", value.cv(), AnalyticsDashboard.barColor(value.cv())),
                                                    new AnalyticsChartSvg.Bar("SV", value.sv(), AnalyticsDashboard.barColor(value.sv())))),
                                            "Сводные CV и SV"))),
                    AnalyticsDashboard.muted("Проекты без EVM не входят в суммы. CPI и SPI рассчитаны по суммам, а не как среднее индексов.")));
            if (value.bac() == null) totals.add(AnalyticsDashboard.muted(
                    "BAC недоступен: не все исторические расчёты содержат снимок бюджета."));
        }
        PortfolioForecastSummaryResponse forecast = summary.forecast();
        totals.add(AnalyticsDashboard.section("Сводный прогноз",
                moneyMetric("Сумма доступных EAC", forecast == null ? null : forecast.eacTotal(),
                        "Прогнозная стоимость проектов, для которых EAC рассчитан"),
                AnalyticsDashboard.muted("Проекты с отсутствующим EAC не включены. Сумма может охватывать не весь портфель, поэтому напрямую с общим BAC не сравнивается.")));
    }

    private void renderComparison(List<ProjectAnalyticsResponse> rows) {
        comparison.removeAll();
        if (rows.isEmpty()) return;
        List<AnalyticsChartSvg.Bar> statuses = new ArrayList<>();
        for (ProjectStatus status : ProjectStatus.values()) {
            long count = rows.stream().filter(row -> row.project().status() == status).count();
            String label = switch (status) {
                case PLANNED -> "План";
                case IN_PROGRESS -> "В работе";
                case COMPLETED -> "Завершены";
                case CANCELLED -> "Отменены";
            };
            String color = switch (status) {
                case PLANNED -> AnalyticsChartSvg.NEUTRAL;
                case IN_PROGRESS -> AnalyticsChartSvg.PLAN;
                case COMPLETED -> AnalyticsChartSvg.POSITIVE;
                case CANCELLED -> AnalyticsChartSvg.NEGATIVE;
            };
            statuses.add(new AnalyticsChartSvg.Bar(label, BigDecimal.valueOf(count), color));
        }
        List<AnalyticsChartSvg.IndexRow> indices = rows.stream().limit(10)
                .map(row -> new AnalyticsChartSvg.IndexRow(row.project().name(),
                        row.evm() == null ? null : row.evm().cpi(),
                        row.evm() == null ? null : row.evm().spi())).toList();
        comparison.add(
                AnalyticsDashboard.section("Статусы проектов на странице",
                        AnalyticsDashboard.chart(AnalyticsChartSvg.bars(statuses), "Количество проектов по статусам на странице"),
                        AnalyticsDashboard.muted("Проектов на текущей странице: " + rows.size())),
                AnalyticsDashboard.section("Сравнение CPI и SPI",
                        AnalyticsDashboard.chart(AnalyticsChartSvg.compareIndices(indices), "Индексы CPI и SPI по проектам, норма 1", "640px"),
                        AnalyticsDashboard.muted("Первые " + indices.size() + " из " + rows.size()
                                + " проектов текущей страницы в порядке таблицы. Полные названия и значения – в таблице.")));
    }

    private static String count(Integer value) { return value == null ? "–" : value.toString(); }

    private static Div moneyMetric(String title, BigDecimal value, String hint) {
        return AnalyticsDashboard.metric(title, value == null ? "Нет данных" : AnalyticsUiLabels.money(value),
                hint, null, null);
    }

    private static Div deviationMetric(String title, BigDecimal value, String hint, String positive, String negative) {
        String status = value == null ? null : value.signum() > 0 ? positive : value.signum() < 0 ? negative : "Без отклонения";
        return AnalyticsDashboard.metric(title, value == null ? "Нет данных" : AnalyticsUiLabels.money(value),
                hint, status, AnalyticsDashboard.deviationColor(value));
    }

    private static Div indexMetric(String title, BigDecimal value, String hint) {
        BigDecimal deviation = value == null ? null : value.subtract(BigDecimal.ONE);
        String status = deviation == null ? null : deviation.signum() > 0 ? "Выше плана" : deviation.signum() < 0 ? "Ниже плана" : "По плану";
        return AnalyticsDashboard.metric(title, value == null ? "Нет данных" : AnalyticsUiLabels.ratio(value),
                hint, status, AnalyticsDashboard.deviationColor(deviation));
    }

    private static Span coloredValue(BigDecimal value, boolean index) {
        Span text = new Span(value == null ? "–" : index ? AnalyticsUiLabels.ratio(value) : AnalyticsUiLabels.money(value));
        BigDecimal deviation = value == null ? null : index ? value.subtract(BigDecimal.ONE) : value;
        String color = AnalyticsDashboard.deviationColor(deviation);
        if (color != null) text.getStyle().set("color", color).set("font-weight", "600");
        return text;
    }

    private void configureGrid() {
        grid.addColumn(row -> row.project().name()).setHeader("Проект").setAutoWidth(true);
        grid.addColumn(row -> row.project().managerName()).setHeader("Руководитель").setAutoWidth(true);
        grid.addComponentColumn(row -> ProjectStatusLabels.badge(row.project().status()))
                .setHeader("Статус").setAutoWidth(true);
        grid.addColumn(row -> row.evm() == null ? "–" : AnalyticsUiLabels.money(row.evm().bac()))
                .setHeader("BAC").setAutoWidth(true);
        grid.addComponentColumn(row -> coloredValue(row.evm() == null ? null : row.evm().cv(), false))
                .setHeader("CV").setAutoWidth(true);
        grid.addComponentColumn(row -> coloredValue(row.evm() == null ? null : row.evm().sv(), false))
                .setHeader("SV").setAutoWidth(true);
        grid.addComponentColumn(row -> coloredValue(row.evm() == null ? null : row.evm().cpi(), true))
                .setHeader("CPI").setAutoWidth(true);
        grid.addComponentColumn(row -> coloredValue(row.evm() == null ? null : row.evm().spi(), true))
                .setHeader("SPI").setAutoWidth(true);
        grid.addColumn(row -> row.forecast() == null ? "–" : AnalyticsUiLabels.money(row.forecast().eac()))
                .setHeader("EAC").setAutoWidth(true);
        grid.addComponentColumn(row -> {
            String text = PortfolioAnalyticsUiLabels.projectAssessment(row);
            Span badge = new Span(text);
            badge.getElement().getThemeList().add("badge");
            if (PortfolioAnalyticsUiLabels.problematic(row)) {
                badge.getElement().getThemeList().add("error");
            } else if (row.evm() == null) {
                badge.getElement().getThemeList().add("contrast");
            } else if (row.evm().assessment() != null
                    && Boolean.FALSE.equals(row.evm().assessment().problematic())) {
                badge.getElement().getThemeList().add("success");
            }
            return badge;
        }).setHeader("Оценка").setAutoWidth(true);
        grid.addComponentColumn(row -> {
            Button open = new Button("Аналитика проекта", event -> getUI().ifPresent(
                    ui -> ui.navigate(ProjectAnalyticsView.class, row.project().id())));
            open.getElement().getThemeList().add("small");
            return open;
        }).setHeader("Действия").setAutoWidth(true);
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
        HorizontalLayout row = new HorizontalLayout(pageInfo, previous, next);
        row.setWidthFull();
        row.expand(pageInfo);
        row.setAlignItems(FlexComponent.Alignment.CENTER);
        return row;
    }

    private void clearData(String message) {
        counts.setText(message);
        totals.removeAll();
        comparison.removeAll();
        grid.setItems(List.of());
        pageInfo.setText("Нет данных");
        previous.setEnabled(false);
        next.setEnabled(false);
    }

    private enum SortOption {
        NAME_ASC("name,asc", "Название А–Я"),
        NAME_DESC("name,desc", "Название Я–А"),
        MANAGER_ASC("managerName,asc", "По руководителю"),
        STATUS_ASC("status,asc", "По статусу"),
        CPI_ASC("cpi,asc", "CPI: по возрастанию"),
        SPI_ASC("spi,asc", "SPI: по возрастанию"),
        CV_ASC("cv,asc", "CV: по возрастанию"),
        EAC_DESC("eac,desc", "EAC: по убыванию");

        private final String value;
        private final String label;

        SortOption(String value, String label) {
            this.value = value;
            this.label = label;
        }

        String value() { return value; }
        String label() { return label; }
    }
}
