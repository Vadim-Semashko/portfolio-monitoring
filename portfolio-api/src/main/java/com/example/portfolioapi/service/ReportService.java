package com.example.portfolioapi.service;

import com.example.portfolioapi.dto.analytics.PortfolioAnalyticsResponse;
import com.example.portfolioapi.dto.analytics.ProjectAnalyticsResponse;
import com.example.portfolioapi.dto.project.ProjectResponse;
import com.example.portfolioapi.dto.report.PortfolioReportResponse;
import com.example.portfolioapi.dto.report.PortfolioReportSnapshotResponse;
import com.example.portfolioapi.dto.report.ProjectReportEntryResponse;
import com.example.portfolioapi.dto.report.ProjectReportResponse;
import com.example.portfolioapi.dto.report.ReportCriteriaResponse;
import com.example.portfolioapi.dto.report.ReportWarningCode;
import com.example.portfolioapi.dto.report.ReportWarningResponse;
import com.example.portfolioapi.entity.EarnedValueCalculation;
import com.example.portfolioapi.entity.Forecast;
import com.example.portfolioapi.entity.Project;
import com.example.portfolioapi.repository.EarnedValueCalculationRepository;
import com.example.portfolioapi.repository.ForecastRepository;
import com.example.portfolioapi.repository.ProjectRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

@Service
public class ReportService {
    private static final int PAGE_SIZE = 100;
    private final ProjectAccessService projectAccessService;
    private final AnalyticsService analyticsService;
    private final ProjectRepository projectRepository;
    private final EarnedValueCalculationRepository calculationRepository;
    private final ForecastRepository forecastRepository;
    private final EarnedValueService earnedValueService;
    private final ForecastService forecastService;

    public ReportService(ProjectAccessService projectAccessService, AnalyticsService analyticsService,
                         ProjectRepository projectRepository, EarnedValueCalculationRepository calculationRepository,
                         ForecastRepository forecastRepository, EarnedValueService earnedValueService,
                         ForecastService forecastService) {
        this.projectAccessService = projectAccessService;
        this.analyticsService = analyticsService;
        this.projectRepository = projectRepository;
        this.calculationRepository = calculationRepository;
        this.forecastRepository = forecastRepository;
        this.earnedValueService = earnedValueService;
        this.forecastService = forecastService;
    }

    @Transactional(readOnly = true)
    public ProjectReportResponse getProjectReport(Long projectId, LocalDate reportDate,
                                                  LocalDate fromDate, LocalDate toDate, String username) {
        Project project = projectAccessService.requireViewAccess(projectId, username);
        ReportCriteriaResponse criteria = validateCriteria(reportDate, fromDate, toDate);
        List<EarnedValueCalculation> calculations = reportDate != null
                ? calculationRepository.findByProjectIdAndReportDate(projectId, reportDate).map(List::of).orElseGet(List::of)
                : calculationRepository.findByProjectIdAndReportDateBetweenOrderByReportDateAsc(projectId, fromDate, toDate);
        if (calculations.isEmpty()) {
            throw reportDataNotFound("За выбранную дату или период отсутствуют сохранённые расчёты EVM");
        }
        List<Long> calculationIds = calculations.stream().map(EarnedValueCalculation::getId).toList();
        Map<Long, Forecast> forecasts = new HashMap<>();
        forecastRepository.findByCalculationIdIn(calculationIds).forEach(f -> forecasts.put(f.getCalculation().getId(), f));
        List<ProjectReportEntryResponse> entries = calculations.stream()
                .sorted(Comparator.comparing(EarnedValueCalculation::getReportDate))
                .map(c -> new ProjectReportEntryResponse(c.getReportDate(), earnedValueService.toResponse(c),
                        forecasts.containsKey(c.getId()) ? forecastService.toResponse(forecasts.get(c.getId())) : null))
                .toList();
        return new ProjectReportResponse(toProjectResponse(project), criteria, OffsetDateTime.now(ZoneOffset.UTC), entries);
    }

    @Transactional(readOnly = true)
    public PortfolioReportResponse getPortfolioReport(Long portfolioId, LocalDate reportDate,
                                                      LocalDate fromDate, LocalDate toDate, String username) {
        ReportCriteriaResponse criteria = validateCriteria(reportDate, fromDate, toDate);
        LocalDate accessDate = reportDate != null ? reportDate : fromDate;

        PortfolioAnalyticsResponse access = analyticsService.getPortfolioAnalytics(
                portfolioId, accessDate, username, null, null, null, false, 0, PAGE_SIZE, null);
        List<Project> projects = projectRepository.findByPortfolioId(portfolioId);
        List<Long> projectIds = projects.stream().map(Project::getId).toList();
        if (projectIds.isEmpty()) throw reportDataNotFound("В портфеле нет проектов с расчётами EVM");

        List<EarnedValueCalculation> calculations = reportDate != null
                ? calculationRepository.findByProjectIdInAndReportDate(projectIds, reportDate)
                : calculationRepository.findByProjectIdInAndReportDateBetween(projectIds, fromDate, toDate);
        if (calculations.isEmpty()) {
            throw reportDataNotFound("За выбранную дату или период отсутствуют сохранённые расчёты EVM в портфеле");
        }

        List<LocalDate> dates = calculations.stream().map(EarnedValueCalculation::getReportDate).distinct().sorted().toList();
        List<PortfolioReportSnapshotResponse> snapshots = new ArrayList<>();
        Set<Long> withoutEvm = new TreeSet<>();
        Set<Long> withoutForecast = new TreeSet<>();
        for (LocalDate date : dates) {
            PortfolioAnalyticsResponse first = analyticsService.getPortfolioAnalytics(
                    portfolioId, date, username, null, null, null, false, 0, PAGE_SIZE, null);
            List<ProjectAnalyticsResponse> allProjects = new ArrayList<>(first.projects().content());
            for (int page = 1; page < first.projects().totalPages(); page++) {
                PortfolioAnalyticsResponse next = analyticsService.getPortfolioAnalytics(
                        portfolioId, date, username, null, null, null, false, page, PAGE_SIZE, null);
                allProjects.addAll(next.projects().content());
            }
            for (ProjectAnalyticsResponse item : allProjects) {
                if (item.evm() == null) withoutEvm.add(item.project().id());
                else if (item.forecast() == null) withoutForecast.add(item.project().id());
            }
            snapshots.add(new PortfolioReportSnapshotResponse(date, first.summary(), allProjects));
        }

        List<ReportWarningResponse> warnings = new ArrayList<>();
        warnings.add(new ReportWarningResponse(ReportWarningCode.HISTORICAL_PORTFOLIO_MEMBERSHIP_NOT_TRACKED,
                "Историческая принадлежность проектов портфелям не сохраняется. Использован текущий состав портфеля.", List.of()));
        if (!withoutEvm.isEmpty()) warnings.add(new ReportWarningResponse(ReportWarningCode.PROJECTS_WITHOUT_EVM,
                "Для некоторых проектов отсутствуют расчёты EVM на одну или несколько отчётных дат.", List.copyOf(withoutEvm)));
        if (!withoutForecast.isEmpty())
            warnings.add(new ReportWarningResponse(ReportWarningCode.PROJECTS_WITHOUT_FORECAST,
                    "Для некоторых проектов отсутствуют прогнозы на одну или несколько отчётных дат.", List.copyOf(withoutForecast)));

        return new PortfolioReportResponse(access.portfolio(), criteria, OffsetDateTime.now(ZoneOffset.UTC), snapshots, warnings);
    }

    private ReportCriteriaResponse validateCriteria(LocalDate reportDate, LocalDate fromDate, LocalDate toDate) {
        if (reportDate != null) {
            if (fromDate != null || toDate != null)
                throw badRequest("Передавайте либо reportDate, либо пару fromDate и toDate");
            return new ReportCriteriaResponse(reportDate, null, null);
        }
        if (fromDate == null || toDate == null)
            throw badRequest("Укажите reportDate либо одновременно fromDate и toDate");
        if (fromDate.isAfter(toDate)) throw badRequest("fromDate не может быть позже toDate");
        return new ReportCriteriaResponse(null, fromDate, toDate);
    }

    private ProjectResponse toProjectResponse(Project p) {
        return new ProjectResponse(p.getId(), p.getPortfolio().getId(), p.getPortfolio().getName(),
                p.getManager().getId(), p.getManager().getFullName(), p.getName(), p.getDescription(),
                p.getStartDate(), p.getEndDate(), p.getStatus());
    }

    private ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }

    private ResponseStatusException reportDataNotFound(String message) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, message);
    }
}
