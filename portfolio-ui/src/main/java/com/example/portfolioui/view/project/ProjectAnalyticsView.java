package com.example.portfolioui.view.project;

import com.example.portfolioui.view.MainLayout;
import com.example.portfolioui.client.AnalyticsApiClient;
import com.example.portfolioui.client.EarnedValueApiClient;
import com.example.portfolioui.client.ForecastApiClient;
import com.example.portfolioui.client.ProjectApiClient;
import com.example.portfolioui.dto.analytics.ProjectAnalyticsResponse;
import com.example.portfolioui.dto.evm.CalculationWarningResponse;
import com.example.portfolioui.dto.evm.EarnedValueResponse;
import com.example.portfolioui.dto.evm.ProjectAssessmentResponse;
import com.example.portfolioui.dto.forecast.ForecastResponse;
import com.example.portfolioui.dto.project.ProjectResponse;
import com.example.portfolioui.ui.UiNotifications;
import com.example.portfolioui.view.report.ProjectReportView;
import com.example.portfolioui.view.portfolio.ProjectStatusLabels;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.H3;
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

    private final H2 title = new H2("Аналитика проекта");
    private final Paragraph projectInfo = new Paragraph();
    private final DatePicker reportDate = new DatePicker("Отчётная дата");
    private final Span selectedInfo = new Span();
    private final Span dateError = new Span();
    private final Button viewDate = new Button("Показать на дату");
    private final Button viewLatest = new Button("Последний расчёт");
    private final Button calculateEvm = new Button("Рассчитать EVM");
    private final Button calculateForecast = new Button("Рассчитать прогноз");
    private final VerticalLayout evmDetails = new VerticalLayout();
    private final VerticalLayout forecastDetails = new VerticalLayout();
    private final VerticalLayout warningDetails = new VerticalLayout();
    private final CalculationHistoryPanel history;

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

        setSizeFull();
        setSpacing(true);
        setPadding(true);
        title.getStyle().set("margin", "0");
        reportDate.setValue(LocalDate.now());
        reportDate.setWidth("180px");
        calculateEvm.getElement().getThemeList().add("primary");
        calculateForecast.getElement().getThemeList().add("primary");
        viewDate.addClickListener(event -> displaySelected());
        viewLatest.addClickListener(event -> loadAnalytics(null));
        calculateEvm.addClickListener(event -> performEvmCalculation());
        calculateForecast.addClickListener(event -> performForecastCalculation());

        Button back = new Button("Назад к проекту", event -> {
            if (project != null) getUI().ifPresent(ui -> ui.navigate(ProjectDetailsView.class, project.id()));
        });
        Button reportsButton = new Button("Отчёты", event -> {
            if (project != null) getUI().ifPresent(ui -> ui.navigate(ProjectReportView.class, project.id()));
        });
        HorizontalLayout header = new HorizontalLayout(title, reportsButton, back);
        header.setWidthFull();
        header.setAlignItems(FlexComponent.Alignment.CENTER);
        header.expand(title);
        header.setWrap(true);
        dateError.getStyle().set("color", "var(--lumo-error-text-color)");
        add(header, projectInfo, buildControls(), dateError,
                new Paragraph("Просмотр показывает только сохранённые расчёты. После отдельного "
                        + "пересчёта EVM прежний прогноз может устареть — для его обновления "
                        + "выполните «Рассчитать прогноз»."), selectedInfo);
        evmDetails.setPadding(false);
        evmDetails.setWidthFull();
        forecastDetails.setPadding(false);
        forecastDetails.setWidthFull();
        warningDetails.setPadding(false);
        warningDetails.setWidthFull();
        add(evmDetails, forecastDetails, warningDetails, history);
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
            title.setText("Аналитика: " + project.name());
            projectInfo.setText("Портфель: " + project.portfolioName() + " · Статус: "
                    + ProjectStatusLabels.label(project.status()));
            boolean calculable = AnalyticsUiRules.canCalculate(project.status());
            calculateEvm.setEnabled(calculable);
            calculateForecast.setEnabled(calculable);
            history.showProject(projectId);
            loadAnalytics(null);
        } catch (RuntimeException error) {
            project = null;
            title.setText("Аналитика недоступна");
            projectInfo.setText("Не удалось получить сведения о проекте или доступ запрещён.");
            calculateEvm.setEnabled(false);
            calculateForecast.setEnabled(false);
            history.clearProject();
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
        evmDetails.add(new H3("Показатели освоенного объёма (EVM)"));
        if (value == null) {
            evmDetails.add(new Paragraph("За эту дату расчёт EVM не сохранён."));
            return;
        }
        evmDetails.add(row(
                "BAC — " + AnalyticsUiLabels.money(value.bac()),
                "PV — " + AnalyticsUiLabels.money(value.pv()),
                "EV — " + AnalyticsUiLabels.money(value.ev()),
                "AC — " + AnalyticsUiLabels.money(value.ac())
        ));
        evmDetails.add(row(
                "CV — " + AnalyticsUiLabels.money(value.cv()),
                "SV — " + AnalyticsUiLabels.money(value.sv()),
                "CPI — " + AnalyticsUiLabels.ratio(value.cpi()),
                "SPI — " + AnalyticsUiLabels.ratio(value.spi())
        ));
        evmDetails.add(new Paragraph("Плановые даты снимка: "
                + AnalyticsUiLabels.date(value.plannedStartDate()) + " — "
                + AnalyticsUiLabels.date(value.plannedEndDate())));
        ProjectAssessmentResponse assessment = value.assessment();
        if (assessment != null) {
            evmDetails.add(new Paragraph("Отклонение стоимости: "
                    + AnalyticsUiLabels.cost(assessment.costDeviation())
                    + "; сроков: " + AnalyticsUiLabels.schedule(assessment.scheduleDeviation())));
            evmDetails.add(new Paragraph("Эффективность стоимости (CPI): "
                    + AnalyticsUiLabels.index(assessment.cpiAssessment())
                    + "; сроков (SPI): " + AnalyticsUiLabels.index(assessment.spiAssessment())));
            if (Boolean.TRUE.equals(assessment.problematic())) {
                Span attention = new Span("Проект имеет неблагоприятные показатели исполнения.");
                attention.getStyle().set("color", "var(--lumo-error-text-color)");
                evmDetails.add(attention);
            }
        }
    }

    private void renderForecast(ForecastResponse value) {
        forecastDetails.removeAll();
        forecastDetails.add(new H3("Прогноз завершения"));
        if (value == null) {
            forecastDetails.add(new Paragraph("Прогноз за эту дату не сохранён."));
            return;
        }
        forecastDetails.add(row(
                "EAC — " + AnalyticsUiLabels.money(value.eac()),
                "Плановая длительность — " + days(value.plannedDuration()),
                "Прогноз длительности — " + days(value.estimatedDuration()),
                "Прогноз даты завершения — " + AnalyticsUiLabels.date(value.estimatedEndDate())
        ));
        forecastDetails.add(new Paragraph("Плановое завершение из снимка: "
                + AnalyticsUiLabels.date(value.plannedEndDate())));
    }

    private void renderWarnings(EarnedValueResponse evmValue, ForecastResponse forecastValue) {
        warningDetails.removeAll();
        warningDetails.add(new H3("Предупреждения"));
        int count = addWarnings("EVM", evmValue == null ? null : evmValue.warnings());
        count += addWarnings("Прогноз", forecastValue == null ? null : forecastValue.warnings());
        if (count == 0) warningDetails.add(new Paragraph("Предупреждений нет."));
    }

    private int addWarnings(String heading, List<CalculationWarningResponse> warnings) {
        if (warnings == null || warnings.isEmpty()) return 0;
        for (CalculationWarningResponse warning : warnings) {
            Paragraph item = new Paragraph(heading + ": " + AnalyticsUiLabels.warning(warning));
            item.getStyle().set("color", "var(--lumo-error-text-color)");
            warningDetails.add(item);
        }
        return warnings.size();
    }

    private static String days(Integer value) {
        return value == null ? "—" : value + " дн.";
    }

    private static HorizontalLayout row(String... texts) {
        HorizontalLayout layout = new HorizontalLayout();
        layout.setWidthFull();
        layout.setWrap(true);
        for (String text : texts) {
            Span span = new Span(text);
            span.getStyle().set("padding", "0.5rem 0.8rem")
                    .set("background", "var(--lumo-contrast-5pct)")
                    .set("border-radius", "var(--lumo-border-radius-m)");
            layout.add(span);
        }
        return layout;
    }
}
