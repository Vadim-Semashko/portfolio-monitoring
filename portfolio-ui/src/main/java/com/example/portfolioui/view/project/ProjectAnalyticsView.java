package com.example.portfolioui.view.project;

import com.example.portfolioui.view.MainLayout;
import com.example.portfolioui.client.AnalyticsApiClient;
import com.example.portfolioui.client.EarnedValueApiClient;
import com.example.portfolioui.client.ForecastApiClient;
import com.example.portfolioui.client.ProjectApiClient;
import com.example.portfolioui.client.query.DateRange;
import com.example.portfolioui.client.query.PageQuery;
import com.example.portfolioui.dto.common.PageResponse;
import com.example.portfolioui.dto.analytics.ProjectAnalyticsResponse;
import com.example.portfolioui.dto.evm.CalculationWarningResponse;
import com.example.portfolioui.dto.evm.EarnedValueResponse;
import com.example.portfolioui.dto.evm.ProjectAssessmentResponse;
import com.example.portfolioui.dto.forecast.ForecastResponse;
import com.example.portfolioui.dto.project.ProjectResponse;
import com.example.portfolioui.ui.UiNotifications;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEvent;
import com.vaadin.flow.router.HasUrlParameter;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.RolesAllowed;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Route(value = "projects/analytics", layout = MainLayout.class)
@PageTitle("Аналитика проекта | Мониторинг портфеля проектов")
@RolesAllowed({"PORTFOLIO_MANAGER", "PROJECT_MANAGER"})
public class ProjectAnalyticsView extends VerticalLayout implements HasUrlParameter<Long> {
    private final ProjectApiClient projects;
    private final AnalyticsApiClient analytics;
    private final EarnedValueApiClient evm;
    private final ForecastApiClient forecasts;
    private final UiNotifications notifications;

    private final ProjectWorkspaceHeader workspace = new ProjectWorkspaceHeader(ProjectWorkspaceHeader.Section.ANALYTICS);
    private final DatePicker reportDate = new DatePicker("Отчётная дата");
    private final Span selectedInfo = new Span();
    private final Span dateError = new Span();
    private final Button viewDate = new Button("Показать на дату");
    private final Button viewLatest = new Button("Последний расчёт");
    private final Button calculateEvm = new Button("Рассчитать EVM");
    private final Button calculateForecast = new Button("Рассчитать прогноз");
    private final VerticalLayout evmDetails = new VerticalLayout();
    private final VerticalLayout forecastDetails = new VerticalLayout();
    private final VerticalLayout trendDetails = new VerticalLayout();
    private final VerticalLayout warningDetails = new VerticalLayout();
    private final CalculationHistoryPanel history;
    private final Div historySection;

    private ProjectResponse project;

    public ProjectAnalyticsView(
            ProjectApiClient projects,
            AnalyticsApiClient analytics,
            EarnedValueApiClient evm,
            ForecastApiClient forecasts,
            UiNotifications notifications
    ) {
        this.projects = projects;
        this.analytics = analytics;
        this.evm = evm;
        this.forecasts = forecasts;
        this.notifications = notifications;
        this.history = new CalculationHistoryPanel(evm, forecasts, notifications, this::showSavedDate);

        setWidthFull();
        setSpacing(true);
        setPadding(true);
        reportDate.setValue(LocalDate.now());
        reportDate.setWidth("180px");
        calculateForecast.getElement().getThemeList().add("primary");
        viewDate.addClickListener(event -> displaySelected());
        viewLatest.addClickListener(event -> loadAnalytics(null));
        calculateEvm.addClickListener(event -> performEvmCalculation());
        calculateForecast.addClickListener(event -> performForecastCalculation());

        dateError.getStyle().set("color", "var(--lumo-error-text-color)");
        selectedInfo.getStyle().set("font-weight", "600");
        add(workspace, AnalyticsDashboard.section("Отчётная дата и расчёт", buildControls(),
                AnalyticsDashboard.muted("Просмотр даты не запускает расчёт. Прогноз включает пересчёт EVM."),
                dateError, selectedInfo));
        calculateEvm.setTooltipText("Пересчитывает показатели EVM. Сохранённый прогноз может устареть.");
        calculateForecast.setTooltipText("Пересчитывает EVM и прогноз стоимости и сроков.");
        viewLatest.setTooltipText("Показывает последний сохранённый расчёт, не выполняя новый.");
        evmDetails.setPadding(false);
        evmDetails.setWidthFull();
        forecastDetails.setPadding(false);
        forecastDetails.setWidthFull();
        warningDetails.setPadding(false);
        warningDetails.setWidthFull();
        trendDetails.setPadding(false);
        trendDetails.setWidthFull();
        historySection = AnalyticsDashboard.section("Сохранённые расчёты", history);
        historySection.setVisible(false);
        add(warningDetails, evmDetails, forecastDetails, trendDetails, historySection);
        showEmpty("Выберите проект, чтобы посмотреть аналитику.");
    }

    @Override
    public void setParameter(BeforeEvent event, Long projectId) {
        if (projectId == null || projectId <= 0) {
            event.rerouteTo(ProjectsView.class);
            return;
        }
        try {
            project = projects.get(projectId);
            workspace.showProject(project);
            boolean calculable = AnalyticsUiRules.canCalculate(project.status());
            calculateEvm.setEnabled(calculable);
            calculateForecast.setEnabled(calculable);
            historySection.setVisible(true);
            history.showProject(projectId);
            loadAnalytics(null);
            refreshTrend();
        } catch (RuntimeException error) {
            project = null;
            workspace.unavailable();
            calculateEvm.setEnabled(false);
            calculateForecast.setEnabled(false);
            history.clearProject();
            historySection.setVisible(false);
            trendDetails.removeAll();
            showEmpty("Нет доступных аналитических данных.");
            notifications.error(error);
        }
    }

    private HorizontalLayout buildControls() {
        HorizontalLayout controls = new HorizontalLayout(reportDate, viewDate, viewLatest,
                calculateEvm, calculateForecast);
        controls.setAlignItems(FlexComponent.Alignment.END);
        controls.setWrap(true);
        controls.setWidthFull();
        return controls;
    }

    private void displaySelected() {
        LocalDate date = validatedDate();
        if (date != null) loadAnalytics(date);
    }

    private void performEvmCalculation() {
        LocalDate date = validatedDate();
        if (date == null || project == null || !AnalyticsUiRules.canCalculate(project.status())) return;
        try {
            evm.calculate(project.id(), date);
            notifications.success("Показатели EVM рассчитаны.");
            loadAnalytics(date);
            history.refresh();
            refreshTrend();
        } catch (RuntimeException error) {
            notifications.error(error);
        }
    }

    private void performForecastCalculation() {
        LocalDate date = validatedDate();
        if (date == null || project == null || !AnalyticsUiRules.canCalculate(project.status())) return;
        try {
            forecasts.calculate(project.id(), date);
            notifications.success("Прогноз и EVM рассчитаны.");
            loadAnalytics(date);
            history.refresh();
            refreshTrend();
        } catch (RuntimeException error) {
            notifications.error(error);
        }
    }

    private LocalDate validatedDate() {
        if (project == null) return null;
        LocalDate date = reportDate.getValue();
        String error = AnalyticsUiRules.reportDateError(date, project.startDate(), LocalDate.now());
        dateError.setText(error == null ? "" : error);
        return error == null ? date : null;
    }

    private void showSavedDate(LocalDate date) {
        if (date == null || project == null) return;
        reportDate.setValue(date);
        loadAnalytics(date);
    }

    private void loadAnalytics(LocalDate date) {
        if (project == null) return;
        dateError.setText("");
        try {

            ProjectAnalyticsResponse result = analytics.project(project.id(), date);
            if (date == null && result.reportDate() != null) {
                reportDate.setValue(result.reportDate());
            }
            selectedInfo.setText(result.reportDate() == null
                    ? "За выбранную дату сохранённых расчётов нет."
                    : "Сохранённый расчёт за " + AnalyticsUiLabels.date(result.reportDate()));
            renderEvm(result.evm());
            renderForecast(result.forecast());
            renderWarnings(result.evm(), result.forecast());
        } catch (RuntimeException error) {
            showEmpty("Не удалось загрузить аналитику.");
            notifications.error(error);
        }
    }

    private void showEmpty(String message) {
        selectedInfo.setText(message);
        evmDetails.removeAll();
        forecastDetails.removeAll();
        warningDetails.removeAll();
    }

    private void renderEvm(EarnedValueResponse value) {
        evmDetails.removeAll();
        if (value == null) {
            evmDetails.add(AnalyticsDashboard.section("Показатели освоенного объёма (EVM)",
                    AnalyticsDashboard.muted("За эту дату расчёт EVM не сохранён.")));
            return;
        }
        ProjectAssessmentResponse assessment = value.assessment();
        Div indicators = AnalyticsDashboard.grid("12rem",
                metric("Бюджет · BAC", value.bac(), "Полная плановая стоимость работ"),
                metric("Плановый объём · PV", value.pv(), "Стоимость работ, запланированных к отчётной дате"),
                metric("Освоенный объём · EV", value.ev(), "Плановая стоимость фактически выполненных работ"),
                metric("Фактические затраты · AC", value.ac(), "Зарегистрированные затраты к отчётной дате"));
        Div deviations = AnalyticsDashboard.grid("12rem",
                AnalyticsDashboard.metric("Отклонение стоимости · CV", AnalyticsUiLabels.money(value.cv()),
                        "EV − AC; отрицательное значение означает перерасход",
                        assessment == null ? null : AnalyticsUiLabels.cost(assessment.costDeviation()),
                        AnalyticsDashboard.deviationColor(value.cv())),
                AnalyticsDashboard.metric("Отклонение от графика · SV", AnalyticsUiLabels.money(value.sv()),
                        "EV − PV; измеряется в денежных единицах, не в днях",
                        assessment == null ? null : AnalyticsUiLabels.schedule(assessment.scheduleDeviation()),
                        AnalyticsDashboard.deviationColor(value.sv())),
                AnalyticsDashboard.metric("Индекс затрат · CPI", AnalyticsUiLabels.ratio(value.cpi()),
                        "EV / AC; значение меньше 1 означает низкую эффективность затрат",
                        assessment == null ? null : AnalyticsUiLabels.index(assessment.cpiAssessment()),
                        indexColor(value.cpi())),
                AnalyticsDashboard.metric("Индекс сроков · SPI", AnalyticsUiLabels.ratio(value.spi()),
                        "EV / PV; значение меньше 1 означает отставание от плана",
                        assessment == null ? null : AnalyticsUiLabels.index(assessment.spiAssessment()),
                        indexColor(value.spi())));
        Div metrics = AnalyticsDashboard.section("Показатели освоенного объёма (EVM)",
                indicators, deviations, AnalyticsDashboard.muted("Плановые сроки сохранённого расчёта: "
                        + AnalyticsUiLabels.date(value.plannedStartDate()) + " – "
                        + AnalyticsUiLabels.date(value.plannedEndDate())));
        if (assessment != null && Boolean.TRUE.equals(assessment.problematic())) {
            Span attention = new Span("Требует внимания: выявлены неблагоприятные показатели исполнения.");
            attention.getStyle().set("color", "var(--lumo-error-text-color, #b91c1c)").set("font-weight", "600");
            metrics.add(attention);
        }
        Div charts = AnalyticsDashboard.grid("23rem",
                chartSection("План, освоено и затраты", "Денежные единицы · выбранная отчётная дата",
                        new AnalyticsChartSvg.Bar("PV", value.pv(), AnalyticsChartSvg.PLAN),
                        new AnalyticsChartSvg.Bar("EV", value.ev(), AnalyticsChartSvg.EARNED),
                        new AnalyticsChartSvg.Bar("AC", value.ac(), AnalyticsChartSvg.ACTUAL)),
                chartSection("Отклонения от плана", "Денежные единицы · отрицательные значения слева от нуля",
                        new AnalyticsChartSvg.Bar("CV", value.cv(), AnalyticsDashboard.barColor(value.cv())),
                        new AnalyticsChartSvg.Bar("SV", value.sv(), AnalyticsDashboard.barColor(value.sv()))));
        evmDetails.add(metrics, charts);
    }

    private void renderForecast(ForecastResponse value) {
        forecastDetails.removeAll();
        if (value == null) {
            forecastDetails.add(AnalyticsDashboard.section("Прогноз завершения",
                    AnalyticsDashboard.muted("Прогноз за эту дату не сохранён.")));
            return;
        }
        String costAssessment = value.eac() == null || value.bac() == null ? null
                : value.eac().compareTo(value.bac()) > 0 ? "Выше бюджета"
                : value.eac().compareTo(value.bac()) < 0 ? "Ниже бюджета" : "В пределах бюджета";
        String durationAssessment = value.estimatedDuration() == null || value.plannedDuration() == null ? null
                : value.estimatedDuration() > value.plannedDuration() ? "Дольше плана"
                : value.estimatedDuration() < value.plannedDuration() ? "Быстрее плана" : "По плану";
        forecastDetails.add(AnalyticsDashboard.section("Прогноз завершения",
                AnalyticsDashboard.grid("14rem",
                        AnalyticsDashboard.metric("Итоговая стоимость · EAC", AnalyticsUiLabels.money(value.eac()),
                                "Плановый бюджет: " + AnalyticsUiLabels.money(value.bac()), costAssessment,
                                value.bac() == null || value.eac() == null ? null
                                        : AnalyticsDashboard.deviationColor(value.bac().subtract(value.eac()))),
                        AnalyticsDashboard.metric("Ожидаемая длительность", days(value.estimatedDuration()),
                                "Плановая длительность: " + days(value.plannedDuration()), durationAssessment,
                                value.plannedDuration() == null || value.estimatedDuration() == null ? null
                                        : AnalyticsDashboard.deviationColor(BigDecimal.valueOf((long) value.plannedDuration() - value.estimatedDuration()))),
                        AnalyticsDashboard.metric("Ожидаемое завершение", AnalyticsUiLabels.date(value.estimatedEndDate()),
                                "Плановая дата: " + AnalyticsUiLabels.date(value.plannedEndDate()), null, null)),
                AnalyticsDashboard.grid("23rem",
                        chartSection("Бюджет и прогноз", "Денежные единицы",
                                new AnalyticsChartSvg.Bar("BAC", value.bac(), AnalyticsChartSvg.PLAN),
                                new AnalyticsChartSvg.Bar("EAC", value.eac(), AnalyticsChartSvg.ACTUAL)),
                        chartSection("План и прогноз срока", "Дни",
                                new AnalyticsChartSvg.Bar("План", decimal(value.plannedDuration()), AnalyticsChartSvg.PLAN),
                                new AnalyticsChartSvg.Bar("Прогноз", decimal(value.estimatedDuration()), AnalyticsChartSvg.ACTUAL)))));
    }

    private void refreshTrend() {
        trendDetails.removeAll();
        if (project == null) return;
        try {
            PageResponse<EarnedValueResponse> page = evm.history(project.id(), DateRange.all(),
                    PageQuery.of(0, 100, "reportDate,desc"));
            List<AnalyticsChartSvg.Point> points = page.content() == null ? List.of() : page.content().stream()
                    .filter(row -> row.reportDate() != null)
                    .map(row -> new AnalyticsChartSvg.Point(row.reportDate(), row.pv(), row.ev(), row.ac())).toList();
            if (points.isEmpty()) {
                trendDetails.add(AnalyticsDashboard.section("Динамика исполнения",
                        AnalyticsDashboard.muted("График появится после сохранения первого расчёта EVM.")));
                return;
            }
            trendDetails.add(AnalyticsDashboard.section("Динамика исполнения",
                    AnalyticsDashboard.muted("Денежные единицы · последние " + points.size() + " из "
                            + page.totalElements() + " сохранённых расчётов. Не зависит от выбранной даты и фильтров таблицы."),
                    AnalyticsDashboard.chart(AnalyticsChartSvg.trend(points),
                            "Динамика PV, EV и AC по сохранённым отчётным датам"),
                    AnalyticsDashboard.muted(points.size() == 1
                            ? "Для линии динамики необходимы расчёты хотя бы за две даты. Сейчас отображается одна точка."
                            : "Точки соответствуют сохранённым расчётам; отсутствующие значения не заменяются нулями.")));
        } catch (RuntimeException error) {
            trendDetails.add(AnalyticsDashboard.section("Динамика исполнения",
                    AnalyticsDashboard.muted("Не удалось загрузить историю для графика.")));
            notifications.error(error);
        }
    }

    private void renderWarnings(EarnedValueResponse evmValue, ForecastResponse forecastValue) {
        warningDetails.removeAll();
        Div messages = new Div();
        int count = addWarnings(messages, "EVM", evmValue == null ? null : evmValue.warnings());
        count += addWarnings(messages, "Прогноз", forecastValue == null ? null : forecastValue.warnings());
        if (count > 0) warningDetails.add(AnalyticsDashboard.section("Предупреждения · " + count, messages));
    }

    private int addWarnings(Div target, String heading, List<CalculationWarningResponse> warnings) {
        if (warnings == null || warnings.isEmpty()) return 0;
        for (CalculationWarningResponse warning : warnings) {
            Paragraph item = new Paragraph(heading + ": " + AnalyticsUiLabels.warning(warning));
            item.getStyle().set("color", "var(--lumo-error-text-color)").set("margin", "0.3rem 0");
            target.add(item);
        }
        return warnings.size();
    }

    private static Div chartSection(String title, String units, AnalyticsChartSvg.Bar... bars) {
        return AnalyticsDashboard.section(title, AnalyticsDashboard.muted(units),
                AnalyticsDashboard.chart(AnalyticsChartSvg.bars(List.of(bars)), title + ". " + units));
    }

    private static Div metric(String label, BigDecimal value, String hint) {
        return AnalyticsDashboard.metric(label, AnalyticsUiLabels.money(value), hint, null, null);
    }

    private static String indexColor(BigDecimal value) {
        return value == null ? null : AnalyticsDashboard.deviationColor(value.subtract(BigDecimal.ONE));
    }

    private static BigDecimal decimal(Integer value) {
        return value == null ? null : BigDecimal.valueOf(value);
    }

    private static String days(Integer value) {
        return value == null ? "–" : value + " дн.";
    }
}
