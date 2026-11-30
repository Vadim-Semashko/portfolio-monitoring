package com.example.portfolioapi.service;

import com.example.portfolioapi.dto.analytics.PortfolioAnalyticsResponse;
import com.example.portfolioapi.dto.analytics.PortfolioAnalyticsSummaryResponse;
import com.example.portfolioapi.dto.analytics.PortfolioEvmSummaryResponse;
import com.example.portfolioapi.dto.analytics.ProjectAnalyticsResponse;
import com.example.portfolioapi.dto.common.PageResponse;
import com.example.portfolioapi.dto.evm.EarnedValueResponse;
import com.example.portfolioapi.dto.forecast.ForecastResponse;
import com.example.portfolioapi.dto.portfolio.PortfolioResponse;
import com.example.portfolioapi.dto.project.ProjectResponse;
import com.example.portfolioapi.dto.report.PortfolioReportResponse;
import com.example.portfolioapi.dto.report.ProjectReportResponse;
import com.example.portfolioapi.dto.report.ReportWarningCode;
import com.example.portfolioapi.entity.EarnedValueCalculation;
import com.example.portfolioapi.entity.Forecast;
import com.example.portfolioapi.entity.Portfolio;
import com.example.portfolioapi.entity.Project;
import com.example.portfolioapi.entity.ProjectStatus;
import com.example.portfolioapi.entity.Role;
import com.example.portfolioapi.entity.User;
import com.example.portfolioapi.repository.EarnedValueCalculationRepository;
import com.example.portfolioapi.repository.ForecastRepository;
import com.example.portfolioapi.repository.ProjectRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReportServiceTest {
    private static final LocalDate DATE = LocalDate.of(2026, 11, 30);
    @Mock
    private ProjectAccessService projectAccess;
    @Mock
    private AnalyticsService analytics;
    @Mock
    private ProjectRepository projects;
    @Mock
    private EarnedValueCalculationRepository calculations;
    @Mock
    private ForecastRepository forecasts;
    @Mock
    private EarnedValueService evmService;
    @Mock
    private ForecastService forecastService;
    private ReportService service;
    private Portfolio portfolio;
    private Project project;
    private EarnedValueCalculation calculation;
    private EarnedValueResponse evm;
    private Forecast forecast;
    private ForecastResponse forecastResponse;

    @BeforeEach
    void setUp() {
        service = new ReportService(projectAccess, analytics, projects, calculations, forecasts, evmService, forecastService);
        User pm = new User(new Role("PORTFOLIO_MANAGER", "Portfolio manager"), "pm", "hash", "Portfolio Manager", "pm@example.com");
        ReflectionTestUtils.setField(pm, "id", 10L);
        User manager = new User(new Role("PROJECT_MANAGER", "Project manager"), "manager", "hash", "Project Manager", "manager@example.com");
        ReflectionTestUtils.setField(manager, "id", 20L);
        portfolio = new Portfolio(pm, "Portfolio", "Description");
        ReflectionTestUtils.setField(portfolio, "id", 100L);
        project = new Project(portfolio, manager, "Project One", null, LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31));
        ReflectionTestUtils.setField(project, "id", 101L);
        calculation = new EarnedValueCalculation(project, DATE);
        calculation.setCalculationValues(new BigDecimal("1000.00"), LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31),
                new BigDecimal("600.00"), new BigDecimal("500.00"), new BigDecimal("550.00"),
                new BigDecimal("-50.00"), new BigDecimal("-100.00"), new BigDecimal("0.9091"), new BigDecimal("0.8333"), List.of());
        ReflectionTestUtils.setField(calculation, "id", 44L);
        evm = new EarnedValueResponse(44L, 101L, DATE, new BigDecimal("1000.00"), LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31),
                new BigDecimal("600.00"), new BigDecimal("500.00"), new BigDecimal("550.00"), new BigDecimal("-50.00"), new BigDecimal("-100.00"),
                new BigDecimal("0.9091"), new BigDecimal("0.8333"), null, List.of());
        forecast = new Forecast(calculation);
        forecast.setForecastValues(new BigDecimal("1100.00"), 438, LocalDate.of(2027, 3, 14));
        ReflectionTestUtils.setField(forecast, "id", 77L);
        forecastResponse = new ForecastResponse(77L, 101L, 44L, DATE, new BigDecimal("1000.00"), new BigDecimal("0.9091"), new BigDecimal("0.8333"),
                new BigDecimal("1100.00"), 365, 438, LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31), LocalDate.of(2027, 3, 14), List.of());
    }

    @Test
    void projectReportUsesSavedEvmAndForecastWithoutRecalculation() {
        when(projectAccess.requireViewAccess(101L, "manager")).thenReturn(project);
        when(calculations.findByProjectIdAndReportDate(101L, DATE)).thenReturn(Optional.of(calculation));
        when(forecasts.findByCalculationIdIn(List.of(44L))).thenReturn(List.of(forecast));
        when(evmService.toResponse(calculation)).thenReturn(evm);
        when(forecastService.toResponse(forecast)).thenReturn(forecastResponse);
        ProjectReportResponse response = service.getProjectReport(101L, DATE, null, null, "manager");
        assertEquals(1, response.entries().size());
        assertEquals(evm, response.entries().get(0).evm());
        assertEquals(forecastResponse, response.entries().get(0).forecast());
        assertNotNull(response.generatedAt());
        verify(evmService, never()).calculate(any(), any(), any());
    }

    @Test
    void projectReportPeriodReturnsSavedEntriesInAscendingDateOrder() {
        LocalDate earlier = DATE.minusDays(5);
        EarnedValueCalculation oldCalculation = new EarnedValueCalculation(project, earlier);
        oldCalculation.setCalculationValues(new BigDecimal("1000.00"), LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31),
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, null, null, List.of());
        ReflectionTestUtils.setField(oldCalculation, "id", 43L);
        EarnedValueResponse oldEvm = new EarnedValueResponse(43L, 101L, earlier, new BigDecimal("1000.00"),
                LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31), BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                BigDecimal.ZERO, BigDecimal.ZERO, null, null, null, List.of());
        when(projectAccess.requireViewAccess(101L, "manager")).thenReturn(project);
        when(calculations.findByProjectIdAndReportDateBetweenOrderByReportDateAsc(101L, earlier, DATE))
                .thenReturn(List.of(oldCalculation, calculation));
        when(forecasts.findByCalculationIdIn(List.of(43L, 44L))).thenReturn(List.of(forecast));
        when(evmService.toResponse(oldCalculation)).thenReturn(oldEvm);
        when(evmService.toResponse(calculation)).thenReturn(evm);
        when(forecastService.toResponse(forecast)).thenReturn(forecastResponse);

        ProjectReportResponse response = service.getProjectReport(101L, null, earlier, DATE, "manager");

        assertEquals(2, response.entries().size());
        assertEquals(earlier, response.entries().get(0).reportDate());
        assertEquals(DATE, response.entries().get(1).reportDate());
        assertNull(response.entries().get(0).forecast());
        assertEquals(forecastResponse, response.entries().get(1).forecast());
    }

    @Test
    void projectReportRejectsMissingConflictingOrReversedCriteria() {
        when(projectAccess.requireViewAccess(101L, "manager")).thenReturn(project);
        assertEquals(HttpStatus.BAD_REQUEST, assertThrows(ResponseStatusException.class,
                () -> service.getProjectReport(101L, null, null, null, "manager")).getStatusCode());
        assertEquals(HttpStatus.BAD_REQUEST, assertThrows(ResponseStatusException.class,
                () -> service.getProjectReport(101L, DATE, DATE, DATE, "manager")).getStatusCode());
        assertEquals(HttpStatus.BAD_REQUEST, assertThrows(ResponseStatusException.class,
                () -> service.getProjectReport(101L, null, DATE, DATE.minusDays(1), "manager")).getStatusCode());
    }

    @Test
    void projectReportReturns404WhenSelectedDateHasNoEvm() {
        when(projectAccess.requireViewAccess(101L, "manager")).thenReturn(project);
        when(calculations.findByProjectIdAndReportDate(101L, DATE)).thenReturn(Optional.empty());
        assertEquals(HttpStatus.NOT_FOUND, assertThrows(ResponseStatusException.class,
                () -> service.getProjectReport(101L, DATE, null, null, "manager")).getStatusCode());
    }

    @Test
    void portfolioReportReturnsWarningsForMissingEvmAndForecast() {
        Project missingEvmProject = new Project(portfolio, project.getManager(), "Project Two", null,
                LocalDate.of(2026, 2, 1), LocalDate.of(2026, 10, 31));
        ReflectionTestUtils.setField(missingEvmProject, "id", 102L);
        PortfolioResponse portfolioDto = new PortfolioResponse(100L, 10L, "Portfolio Manager", "Portfolio", "Description", OffsetDateTime.now());
        ProjectResponse p1 = new ProjectResponse(101L, 100L, "Portfolio", 20L, "Project Manager", "Project One", null,
                LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31), ProjectStatus.IN_PROGRESS);
        ProjectResponse p2 = new ProjectResponse(102L, 100L, "Portfolio", 20L, "Project Manager", "Project Two", null,
                LocalDate.of(2026, 2, 1), LocalDate.of(2026, 10, 31), ProjectStatus.PLANNED);
        ProjectAnalyticsResponse a1 = new ProjectAnalyticsResponse(p1, DATE, evm, null);
        ProjectAnalyticsResponse a2 = new ProjectAnalyticsResponse(p2, DATE, null, null);
        PortfolioAnalyticsResponse snapshot = new PortfolioAnalyticsResponse(portfolioDto, DATE,
                new PortfolioAnalyticsSummaryResponse(2, 1, 1, 0, 0, 1,
                        new PortfolioEvmSummaryResponse(new BigDecimal("1000.00"), new BigDecimal("600.00"), new BigDecimal("500.00"),
                                new BigDecimal("550.00"), new BigDecimal("-50.00"), new BigDecimal("-100.00"),
                                new BigDecimal("0.9091"), new BigDecimal("0.8333")), null),
                PageResponse.from(new PageImpl<>(List.of(a1, a2), PageRequest.of(0, 100), 2)));
        when(analytics.getPortfolioAnalytics(100L, DATE, "pm", null, null, null, false, 0, 100, null)).thenReturn(snapshot);
        when(projects.findByPortfolioId(100L)).thenReturn(List.of(project, missingEvmProject));
        when(calculations.findByProjectIdInAndReportDate(List.of(101L, 102L), DATE)).thenReturn(List.of(calculation));
        PortfolioReportResponse response = service.getPortfolioReport(100L, DATE, null, null, "pm");
        assertEquals(1, response.snapshots().size());
        assertEquals(2, response.snapshots().get(0).projects().size());
        assertEquals(3, response.warnings().size());
        assertEquals(ReportWarningCode.HISTORICAL_PORTFOLIO_MEMBERSHIP_NOT_TRACKED, response.warnings().get(0).code());
        assertEquals(List.of(102L), response.warnings().get(1).affectedProjectIds());
        assertEquals(ReportWarningCode.PROJECTS_WITHOUT_FORECAST, response.warnings().get(2).code());
    }
}
