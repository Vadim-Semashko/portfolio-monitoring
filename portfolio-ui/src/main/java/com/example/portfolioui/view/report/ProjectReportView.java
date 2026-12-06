package com.example.portfolioui.view.report;

import com.example.portfolioui.view.MainLayout;
import com.example.portfolioui.client.ProjectApiClient;
import com.example.portfolioui.client.ReportApiClient;
import com.example.portfolioui.client.query.ReportSelection;
import com.example.portfolioui.dto.evm.CalculationWarningResponse;
import com.example.portfolioui.dto.evm.EarnedValueResponse;
import com.example.portfolioui.dto.forecast.ForecastResponse;
import com.example.portfolioui.dto.project.ProjectResponse;
import com.example.portfolioui.dto.report.ProjectReportEntryResponse;
import com.example.portfolioui.dto.report.ProjectReportResponse;
import com.example.portfolioui.ui.UiNotifications;
import com.example.portfolioui.view.project.AnalyticsUiLabels;
import com.example.portfolioui.view.project.ProjectAnalyticsView;
import com.example.portfolioui.view.project.ProjectDetailsView;
import com.example.portfolioui.view.project.ProjectsView;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.grid.Grid;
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

import java.util.List;

@Route(value = "projects/reports", layout = MainLayout.class)
@PageTitle("Отчёты проекта | Мониторинг портфеля проектов")
@RolesAllowed({"PORTFOLIO_MANAGER", "PROJECT_MANAGER"})
public class ProjectReportView extends VerticalLayout implements HasUrlParameter<Long> {
    private final ProjectApiClient projects;
    private final ReportApiClient reports;
    private final UiNotifications notifications;
    private final ReportCriteriaPanel criteria = new ReportCriteriaPanel();
    private final ReportExportPanel exportPanel;
    private final H2 title = new H2("Отчёт по проекту");
    private final Span subtitle = new Span();
    private final Span reportInfo = new Span("Выберите дату или период и сформируйте отчёт.");
    private final Grid<ProjectReportEntryResponse> grid = new Grid<>(ProjectReportEntryResponse.class, false);
    private final VerticalLayout rowDetails = new VerticalLayout();
    private final Button generate = new Button("Сформировать отчёт");

    private Long projectId;
    private ReportSelection selectedReport;

    public ProjectReportView(ProjectApiClient projects, ReportApiClient reports, UiNotifications notifications) {
        this.projects = projects;
        this.reports = reports;
        this.notifications = notifications;
        this.exportPanel = new ReportExportPanel(format -> {
            if (projectId == null || selectedReport == null) {
                throw new IllegalStateException("Сначала сформируйте отчёт.");
            }
            return reports.exportProject(projectId, selectedReport, format);
        }, notifications);

        setWidthFull();
        setPadding(true);
        setSpacing(true);
        title.getStyle().set("margin", "0");
        generate.getElement().getThemeList().add("primary");
        generate.addClickListener(event -> loadReport());
        criteria.onChange(this::invalidate);

        grid.setWidthFull();
        grid.setMinHeight("320px");
        configureGrid();
        grid.addItemClickListener(event -> renderDetails(event.getItem()));
        rowDetails.setPadding(false);
        rowDetails.setWidthFull();

        add(buildHeader(), new Paragraph(
                "Отчёт формируется только из ранее сохранённых расчётов EVM и прогнозов. "
                        + "Новые расчёты при просмотре и экспорте не выполняются."),
                criteria, generate, reportInfo, new H3("Сохранённые расчёты"), grid,
                rowDetails, new H3("Экспорт"), exportPanel);
        invalidate();
    }

    @Override
    public void setParameter(BeforeEvent event, Long id) {
        if (id == null || id <= 0) {
            event.rerouteTo(ProjectsView.class);
            return;
        }
        projectId = id;
        invalidate();
        try {
            ProjectResponse project = projects.get(id);
            title.setText("Отчёты проекта: " + project.name());
            subtitle.setText("Портфель: " + project.portfolioName()
                    + " · Руководитель: " + project.managerName());
            generate.setEnabled(true);
        } catch (RuntimeException exception) {
            projectId = null;
            generate.setEnabled(false);
            title.setText("Отчёты проекта недоступны");
            subtitle.setText("Нет доступа к проекту либо он не существует.");
            notifications.error(exception);
        }
    }

    private HorizontalLayout buildHeader() {
        VerticalLayout heading = new VerticalLayout(title, subtitle);
        heading.setPadding(false);
        heading.setSpacing(false);
        Button toProject = new Button("К проекту", event -> {
            if (projectId != null) getUI().ifPresent(ui -> ui.navigate(ProjectDetailsView.class, projectId));
        });
        Button toAnalytics = new Button("Аналитика", event -> {
            if (projectId != null) getUI().ifPresent(ui -> ui.navigate(ProjectAnalyticsView.class, projectId));
        });
        HorizontalLayout actions = new HorizontalLayout(toProject, toAnalytics);
        actions.setWrap(true);
        HorizontalLayout header = new HorizontalLayout(heading, actions);
        header.setWidthFull();
        header.setWrap(true);
        header.setAlignItems(FlexComponent.Alignment.CENTER);
        header.expand(heading);
        return header;
    }

    private void configureGrid() {
        grid.addColumn(row -> AnalyticsUiLabels.date(row.reportDate()))
                .setHeader("Отчётная дата").setAutoWidth(true);
        grid.addColumn(row -> amount(row, "bac")).setHeader("BAC").setAutoWidth(true);
        grid.addColumn(row -> amount(row, "pv")).setHeader("PV").setAutoWidth(true);
        grid.addColumn(row -> amount(row, "ev")).setHeader("EV").setAutoWidth(true);
        grid.addColumn(row -> amount(row, "ac")).setHeader("AC").setAutoWidth(true);
        grid.addColumn(row -> amount(row, "cv")).setHeader("CV").setAutoWidth(true);
        grid.addColumn(row -> amount(row, "sv")).setHeader("SV").setAutoWidth(true);
        grid.addColumn(row -> row.evm() == null ? "—" : AnalyticsUiLabels.ratio(row.evm().cpi()))
                .setHeader("CPI").setAutoWidth(true);
        grid.addColumn(row -> row.evm() == null ? "—" : AnalyticsUiLabels.ratio(row.evm().spi()))
                .setHeader("SPI").setAutoWidth(true);
        grid.addColumn(row -> row.forecast() == null ? "—" : AnalyticsUiLabels.money(row.forecast().eac()))
                .setHeader("EAC").setAutoWidth(true);
        grid.addColumn(row -> row.forecast() == null ? "—" : AnalyticsUiLabels.date(row.forecast().estimatedEndDate()))
                .setHeader("Прогноз завершения").setAutoWidth(true);
    }

    private String amount(ProjectReportEntryResponse row, String field) {
        EarnedValueResponse value = row.evm();
        if (value == null) return "—";
        return switch (field) {
            case "bac" -> AnalyticsUiLabels.money(value.bac());
            case "pv" -> AnalyticsUiLabels.money(value.pv());
            case "ev" -> AnalyticsUiLabels.money(value.ev());
            case "ac" -> AnalyticsUiLabels.money(value.ac());
            case "cv" -> AnalyticsUiLabels.money(value.cv());
            case "sv" -> AnalyticsUiLabels.money(value.sv());
            default -> "—";
        };
    }

    private void loadReport() {
        if (projectId == null) return;
        ReportSelection selection = criteria.selection();
        if (selection == null) return;
        invalidate();
        try {
            ProjectReportResponse result = reports.project(projectId, selection);
            if (result == null || result.project() == null || result.entries() == null) {
                throw new IllegalStateException("API вернул неполный отчёт по проекту.");
            }
            List<ProjectReportEntryResponse> entries = result.entries();
            if (entries.isEmpty()) {
                reportInfo.setText("Сохранённых расчётов за этот период нет.");
                return;
            }
            selectedReport = selection;
            grid.setItems(entries);
            reportInfo.setText(ReportUiLabels.selection(selection)
                    + " · сформирован " + ReportUiLabels.generatedAt(result.generatedAt())
                    + " · записей: " + entries.size());
            rowDetails.removeAll();
            rowDetails.add(new Paragraph("Выберите строку, чтобы увидеть предупреждения и оценку исполнения."));
            exportPanel.setReady(true);
        } catch (RuntimeException error) {
            reportInfo.setText("Не удалось сформировать отчёт. Проверьте выбранные даты и наличие расчётов.");
            notifications.error(error);
        }
    }

    private void invalidate() {
        selectedReport = null;
        exportPanel.setReady(false);
        grid.setItems(List.of());
        rowDetails.removeAll();
        reportInfo.setText("Сформируйте отчёт по выбранной дате или периоду.");
    }

    private void renderDetails(ProjectReportEntryResponse row) {
        rowDetails.removeAll();
        rowDetails.add(new H3("Расчёт за " + AnalyticsUiLabels.date(row.reportDate())));
        EarnedValueResponse evm = row.evm();
        if (evm == null) {
            rowDetails.add(new Paragraph("Показатели EVM отсутствуют."));
        } else {
            if (evm.assessment() != null) {
                rowDetails.add(new Paragraph("По стоимости: " + AnalyticsUiLabels.cost(evm.assessment().costDeviation())
                        + "; по срокам: " + AnalyticsUiLabels.schedule(evm.assessment().scheduleDeviation())
                        + "; CPI: " + AnalyticsUiLabels.index(evm.assessment().cpiAssessment())
                        + "; SPI: " + AnalyticsUiLabels.index(evm.assessment().spiAssessment()) + "."));
            }
            renderCalculationWarnings("Предупреждения EVM", evm.warnings());
        }
        ForecastResponse forecast = row.forecast();
        if (forecast == null) {
            rowDetails.add(new Paragraph("Прогноз на эту дату не сохранён."));
        } else {
            rowDetails.add(new Paragraph("Продолжительность: "
                    + (forecast.estimatedDuration() == null ? "—" : forecast.estimatedDuration() + " дн.")
                    + "; завершение: " + AnalyticsUiLabels.date(forecast.estimatedEndDate())));
            renderCalculationWarnings("Предупреждения прогноза", forecast.warnings());
        }
    }

    private void renderCalculationWarnings(String title, List<CalculationWarningResponse> warnings) {
        if (warnings == null || warnings.isEmpty()) return;
        rowDetails.add(new H3(title));
        for (CalculationWarningResponse warning : warnings) {
            rowDetails.add(new Paragraph("• " + AnalyticsUiLabels.warning(warning)));
        }
    }
}
