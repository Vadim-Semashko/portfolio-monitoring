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
import com.example.portfolioui.view.project.ProjectAnalyticsView;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.datepicker.DatePicker;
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

        setSizeFull();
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
        totals.setSpacing(false);
        totals.setWidthFull();
        grid.setWidthFull();
        grid.setMinHeight("390px");
        configureGrid();
        configureFilters();

        add(buildHeader(), new Paragraph(
                        "Все показатели взяты из сохранённых расчётов EVM и прогнозов на выбранную дату. "
                                + "Просмотр ничего не пересчитывает."),
                buildDateRow(), dateError, buildFilters(),
                counts, totals,
                new H3("Сравнение проектов"), grid, buildPager(),
                new Paragraph("Сводка рассчитывается по всем проектам, подходящим под фильтры, "
                        + "а не только по текущей странице. Проекты без EVM не участвуют в суммах. "
                        + "Исторический состав портфеля не отслеживается: показываются проекты, "
                        + "которые входят в него сейчас."));
        expand(grid);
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
        Button all = new Button("Все портфели", event ->
                getUI().ifPresent(ui -> ui.navigate(PortfoliosView.class)));
        Button reportsButton = new Button("Отчёты", event -> {
            if (portfolioId != null) getUI().ifPresent(ui ->
                    ui.navigate(PortfolioReportView.class, portfolioId));
        });
        HorizontalLayout actions = new HorizontalLayout(reportsButton, back, all);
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
            grid.setItems(result.content() == null ? List.of() : result.content());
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
        counts.setText(PortfolioAnalyticsUiLabels.counts(summary));
        if (summary == null || summary.evm() == null) {
            totals.add(new Paragraph("Сохранённых расчётов EVM за выбранную дату у подходящих проектов нет."));
        } else {
            PortfolioEvmSummaryResponse value = summary.evm();
            totals.add(new H3("Сводные показатели EVM"));
            totals.add(metricRow(
                    "BAC — " + AnalyticsUiLabels.money(value.bac()),
                    "PV — " + AnalyticsUiLabels.money(value.pv()),
                    "EV — " + AnalyticsUiLabels.money(value.ev()),
                    "AC — " + AnalyticsUiLabels.money(value.ac())
            ));
            totals.add(metricRow(
                    "CV — " + AnalyticsUiLabels.money(value.cv()),
                    "SV — " + AnalyticsUiLabels.money(value.sv()),
                    "CPI — " + AnalyticsUiLabels.ratio(value.cpi()),
                    "SPI — " + AnalyticsUiLabels.ratio(value.spi())
            ));
            if (value.bac() == null) {
                totals.add(new Paragraph("BAC недоступен: некоторые исторические расчёты "
                        + "не содержат сохранённого снимка бюджета."));
            }
        }
        PortfolioForecastSummaryResponse forecast = summary == null ? null : summary.forecast();
        totals.add(new H3("Сводный прогноз"));
        totals.add(new Paragraph("Сумма доступных EAC — "
                + AnalyticsUiLabels.money(forecast == null ? null : forecast.eacTotal())
                + ". Прогнозы отсутствующих проектов не подставляются автоматически."));
    }

    private void configureGrid() {
        grid.addColumn(row -> row.project().name()).setHeader("Проект").setAutoWidth(true);
        grid.addColumn(row -> row.project().managerName()).setHeader("Руководитель").setAutoWidth(true);
        grid.addComponentColumn(row -> ProjectStatusLabels.badge(row.project().status()))
                .setHeader("Статус").setAutoWidth(true);
        grid.addColumn(row -> row.evm() == null ? "—" : AnalyticsUiLabels.money(row.evm().bac()))
                .setHeader("BAC").setAutoWidth(true);
        grid.addColumn(row -> row.evm() == null ? "—" : AnalyticsUiLabels.money(row.evm().cv()))
                .setHeader("CV").setAutoWidth(true);
        grid.addColumn(row -> row.evm() == null ? "—" : AnalyticsUiLabels.money(row.evm().sv()))
                .setHeader("SV").setAutoWidth(true);
        grid.addColumn(row -> row.evm() == null ? "—" : AnalyticsUiLabels.ratio(row.evm().cpi()))
                .setHeader("CPI").setAutoWidth(true);
        grid.addColumn(row -> row.evm() == null ? "—" : AnalyticsUiLabels.ratio(row.evm().spi()))
                .setHeader("SPI").setAutoWidth(true);
        grid.addColumn(row -> row.forecast() == null ? "—" : AnalyticsUiLabels.money(row.forecast().eac()))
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
        grid.setItems(List.of());
        pageInfo.setText("Нет данных");
        previous.setEnabled(false);
        next.setEnabled(false);
    }

    private static HorizontalLayout metricRow(String... values) {
        HorizontalLayout row = new HorizontalLayout();
        row.setWidthFull();
        row.setWrap(true);
        for (String text : values) {
            Span metric = new Span(text);
            metric.getStyle().set("padding", "0.5rem 0.8rem")
                    .set("background", "var(--lumo-contrast-5pct)")
                    .set("border-radius", "var(--lumo-border-radius-m)");
            row.add(metric);
        }
        return row;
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
