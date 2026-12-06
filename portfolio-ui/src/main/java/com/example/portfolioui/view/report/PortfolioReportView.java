package com.example.portfolioui.view.report;

import com.example.portfolioui.view.MainLayout;
import com.example.portfolioui.client.PortfolioApiClient;
import com.example.portfolioui.client.ReportApiClient;
import com.example.portfolioui.client.query.ReportSelection;
import com.example.portfolioui.dto.analytics.PortfolioAnalyticsSummaryResponse;
import com.example.portfolioui.dto.analytics.PortfolioEvmSummaryResponse;
import com.example.portfolioui.dto.analytics.PortfolioForecastSummaryResponse;
import com.example.portfolioui.dto.analytics.ProjectAnalyticsResponse;
import com.example.portfolioui.dto.portfolio.PortfolioResponse;
import com.example.portfolioui.dto.report.PortfolioReportResponse;
import com.example.portfolioui.dto.report.PortfolioReportSnapshotResponse;
import com.example.portfolioui.dto.report.ReportWarningResponse;
import com.example.portfolioui.ui.UiNotifications;
import com.example.portfolioui.view.portfolio.PortfolioAnalyticsView;
import com.example.portfolioui.view.portfolio.PortfolioDetailsView;
import com.example.portfolioui.view.portfolio.PortfoliosView;
import com.example.portfolioui.view.portfolio.ProjectStatusLabels;
import com.example.portfolioui.view.project.AnalyticsUiLabels;
import com.example.portfolioui.view.project.ProjectAnalyticsView;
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

@Route(value = "portfolios/reports", layout = MainLayout.class)
@PageTitle("Отчёты портфеля | Мониторинг портфеля проектов")
@RolesAllowed("PORTFOLIO_MANAGER")
public class PortfolioReportView extends VerticalLayout implements HasUrlParameter<Long> {
    private final PortfolioApiClient portfolios;
    private final ReportApiClient reports;
    private final UiNotifications notifications;
    private final ReportCriteriaPanel criteria = new ReportCriteriaPanel();
    private final ReportExportPanel exportPanel;
    private final H2 title = new H2("Отчёт по портфелю");
    private final Span subtitle = new Span();
    private final Span reportInfo = new Span();
    private final Button generate = new Button("Сформировать отчёт");
    private final Grid<PortfolioReportSnapshotResponse> snapshots =
            new Grid<>(PortfolioReportSnapshotResponse.class, false);
    private final Grid<ProjectAnalyticsResponse> projects =
            new Grid<>(ProjectAnalyticsResponse.class, false);
    private final VerticalLayout summary = new VerticalLayout();
    private final VerticalLayout warnings = new VerticalLayout();
    private final Span selectedDate = new Span("Выберите отчётную дату в таблице.");

    private Long portfolioId;
    private ReportSelection selectedReport;

    public PortfolioReportView(PortfolioApiClient portfolios, ReportApiClient reports,
                               UiNotifications notifications) {
        this.portfolios = portfolios;
        this.reports = reports;
        this.notifications = notifications;
        this.exportPanel = new ReportExportPanel(format -> {
            if (portfolioId == null || selectedReport == null) {
                throw new IllegalStateException("Сначала сформируйте отчёт.");
            }
            return reports.exportPortfolio(portfolioId, selectedReport, format);
        }, notifications);

        setWidthFull();
        setPadding(true);
        setSpacing(true);
        title.getStyle().set("margin", "0");
        generate.getElement().getThemeList().add("primary");
        generate.addClickListener(event -> loadReport());
        criteria.onChange(this::invalidate);
        configureSnapshots();
        configureProjects();
        summary.setPadding(false);
        warnings.setPadding(false);
        snapshots.setMinHeight("220px");
        projects.setMinHeight("300px");
        snapshots.setWidthFull();
        projects.setWidthFull();

        add(buildHeader(), new Paragraph(
                "Отчёт использует только сохранённые результаты EVM и прогнозов. "
                + "Исторический состав портфеля не хранится: учитываются проекты, входящие в него сейчас."),
                criteria, generate, reportInfo,
                new H3("Отчётные даты"), snapshots,
                selectedDate, summary,
                new H3("Проекты на выбранную отчётную дату"), projects,
                new H3("Предупреждения отчёта"), warnings,
                new H3("Экспорт"), exportPanel);
        invalidate();
    }

    @Override
    public void setParameter(BeforeEvent event, Long id) {
        if (id == null || id <= 0) {
            event.rerouteTo(PortfoliosView.class);
            return;
        }
        portfolioId = id;
        invalidate();
        try {
            PortfolioResponse portfolio = portfolios.get(id);
            title.setText("Отчёты портфеля: " + portfolio.name());
            subtitle.setText("Руководитель: " + portfolio.managerName());
            generate.setEnabled(true);
        } catch (RuntimeException exception) {
            portfolioId = null;
            generate.setEnabled(false);
            title.setText("Отчёты портфеля недоступны");
            subtitle.setText("Нет доступа к портфелю либо он не существует.");
            notifications.error(exception);
        }
    }

    private HorizontalLayout buildHeader() {
        VerticalLayout heading = new VerticalLayout(title, subtitle);
        heading.setPadding(false);
        heading.setSpacing(false);
        Button toPortfolio = new Button("К портфелю", event -> {
            if (portfolioId != null) getUI().ifPresent(ui -> ui.navigate(PortfolioDetailsView.class, portfolioId));
        });
        Button toAnalytics = new Button("Аналитика", event -> {
            if (portfolioId != null) getUI().ifPresent(ui -> ui.navigate(PortfolioAnalyticsView.class, portfolioId));
        });
        HorizontalLayout actions = new HorizontalLayout(toPortfolio, toAnalytics);
        actions.setWrap(true);
        HorizontalLayout header = new HorizontalLayout(heading, actions);
        header.setWidthFull();
        header.expand(heading);
        header.setAlignItems(FlexComponent.Alignment.CENTER);
        header.setWrap(true);
        return header;
    }

    private void configureSnapshots() {
        snapshots.addColumn(row -> AnalyticsUiLabels.date(row.reportDate()))
                .setHeader("Отчётная дата").setAutoWidth(true);
        snapshots.addColumn(row -> count(row.summary() == null ? null : row.summary().totalProjects()))
                .setHeader("Проектов").setAutoWidth(true);
        snapshots.addColumn(row -> count(row.summary() == null ? null : row.summary().projectsWithEvm()))
                .setHeader("С EVM").setAutoWidth(true);
        snapshots.addColumn(row -> count(row.summary() == null ? null : row.summary().problematicProjects()))
                .setHeader("Проблемных").setAutoWidth(true);
        snapshots.addColumn(row -> row.summary() == null || row.summary().evm() == null
                        ? "—" : AnalyticsUiLabels.money(row.summary().evm().ev()))
                .setHeader("EV").setAutoWidth(true);
        snapshots.addColumn(row -> row.summary() == null || row.summary().evm() == null
                        ? "—" : AnalyticsUiLabels.ratio(row.summary().evm().cpi()))
                .setHeader("CPI").setAutoWidth(true);
        snapshots.addColumn(row -> row.summary() == null || row.summary().evm() == null
                        ? "—" : AnalyticsUiLabels.ratio(row.summary().evm().spi()))
                .setHeader("SPI").setAutoWidth(true);
        snapshots.addItemClickListener(event -> showSnapshot(event.getItem()));
    }

    private void configureProjects() {
        projects.addColumn(row -> row.project() == null ? "—" : row.project().name())
                .setHeader("Проект").setAutoWidth(true);
        projects.addColumn(row -> row.project() == null ? "—" : row.project().managerName())
                .setHeader("Руководитель").setAutoWidth(true);
        projects.addColumn(row -> row.project() == null ? "—" : ProjectStatusLabels.label(row.project().status()))
                .setHeader("Статус").setAutoWidth(true);
        projects.addColumn(row -> row.evm() == null ? "Нет EVM" : AnalyticsUiLabels.money(row.evm().ev()))
                .setHeader("EV").setAutoWidth(true);
        projects.addColumn(row -> row.evm() == null ? "—" : AnalyticsUiLabels.money(row.evm().cv()))
                .setHeader("CV").setAutoWidth(true);
        projects.addColumn(row -> row.evm() == null ? "—" : AnalyticsUiLabels.money(row.evm().sv()))
                .setHeader("SV").setAutoWidth(true);
        projects.addColumn(row -> row.evm() == null ? "—" : AnalyticsUiLabels.ratio(row.evm().cpi()))
                .setHeader("CPI").setAutoWidth(true);
        projects.addColumn(row -> row.evm() == null ? "—" : AnalyticsUiLabels.ratio(row.evm().spi()))
                .setHeader("SPI").setAutoWidth(true);
        projects.addColumn(row -> row.forecast() == null ? "—" : AnalyticsUiLabels.money(row.forecast().eac()))
                .setHeader("EAC").setAutoWidth(true);
        projects.addComponentColumn(row -> {
            Button open = new Button("Аналитика проекта", event -> {
                if (row.project() != null) getUI().ifPresent(
                        ui -> ui.navigate(ProjectAnalyticsView.class, row.project().id()));
            });
            open.setEnabled(row.project() != null);
            open.getElement().getThemeList().add("small");
            return open;
        }).setHeader("Действия").setAutoWidth(true);
    }

    private void loadReport() {
        if (portfolioId == null) return;
        ReportSelection selection = criteria.selection();
        if (selection == null) return;
        invalidate();
        try {
            PortfolioReportResponse report = reports.portfolio(portfolioId, selection);
            if (report == null || report.portfolio() == null || report.snapshots() == null) {
                throw new IllegalStateException("API вернул неполный отчёт по портфелю.");
            }
            List<PortfolioReportSnapshotResponse> rows = report.snapshots();
            if (rows.isEmpty()) {
                reportInfo.setText("За выбранный период сохранённых расчётов нет.");
                return;
            }
            selectedReport = selection;
            snapshots.setItems(rows);
            reportInfo.setText(ReportUiLabels.selection(selection)
                    + " · сформирован " + ReportUiLabels.generatedAt(report.generatedAt())
                    + " · отчётных дат: " + rows.size());
            showWarnings(report.warnings());
            showSnapshot(rows.get(0));
            exportPanel.setReady(true);
        } catch (RuntimeException error) {
            reportInfo.setText("Не удалось сформировать отчёт. Проверьте выбранный период и доступность расчётов.");
            notifications.error(error);
        }
    }

    private void showSnapshot(PortfolioReportSnapshotResponse row) {
        selectedDate.setText("Показатели на " + AnalyticsUiLabels.date(row.reportDate()));
        summary.removeAll();
        PortfolioAnalyticsSummaryResponse value = row.summary();
        if (value == null) {
            summary.add(new Paragraph("Нет сводных показателей на эту дату."));
        } else {
            summary.add(new Paragraph("Проектов: " + count(value.totalProjects())
                    + "; с EVM: " + count(value.projectsWithEvm())
                    + "; без EVM: " + count(value.projectsWithoutEvm())
                    + "; проблемных: " + count(value.problematicProjects()) + "."));
            PortfolioEvmSummaryResponse evm = value.evm();
            if (evm == null) {
                summary.add(new Paragraph("Сохранённых расчётов EVM нет."));
            } else {
                summary.add(new Paragraph("BAC — " + AnalyticsUiLabels.money(evm.bac())
                        + "; PV — " + AnalyticsUiLabels.money(evm.pv())
                        + "; EV — " + AnalyticsUiLabels.money(evm.ev())
                        + "; AC — " + AnalyticsUiLabels.money(evm.ac())));
                summary.add(new Paragraph("CV — " + AnalyticsUiLabels.money(evm.cv())
                        + "; SV — " + AnalyticsUiLabels.money(evm.sv())
                        + "; CPI — " + AnalyticsUiLabels.ratio(evm.cpi())
                        + "; SPI — " + AnalyticsUiLabels.ratio(evm.spi())));
            }
            PortfolioForecastSummaryResponse forecast = value.forecast();
            summary.add(new Paragraph("Сумма доступных прогнозов EAC — "
                    + AnalyticsUiLabels.money(forecast == null ? null : forecast.eacTotal()) + "."));
        }
        projects.setItems(row.projects() == null ? List.of() : row.projects());
    }

    private void showWarnings(List<ReportWarningResponse> values) {
        warnings.removeAll();
        if (values == null || values.isEmpty()) {
            warnings.add(new Paragraph("Предупреждений нет."));
        } else {
            for (ReportWarningResponse warning : values) {
                warnings.add(new Paragraph("• " + ReportUiLabels.warning(warning)));
            }
        }
    }

    private void invalidate() {
        selectedReport = null;
        exportPanel.setReady(false);
        snapshots.setItems(List.of());
        projects.setItems(List.of());
        summary.removeAll();
        warnings.removeAll();
        selectedDate.setText("Выберите отчётную дату в таблице.");
        reportInfo.setText("Сформируйте отчёт по выбранной дате или периоду.");
    }

    private static String count(Integer value) {
        return value == null ? "—" : value.toString();
    }
}
