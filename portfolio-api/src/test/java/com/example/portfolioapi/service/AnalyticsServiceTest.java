package com.example.portfolioapi.service;

import com.example.portfolioapi.dto.analytics.PortfolioAnalyticsResponse;
import com.example.portfolioapi.dto.analytics.ProjectAnalyticsResponse;
import com.example.portfolioapi.dto.evm.CostDeviationStatus;
import com.example.portfolioapi.dto.evm.EarnedValueResponse;
import com.example.portfolioapi.dto.evm.IndexAssessment;
import com.example.portfolioapi.dto.evm.ProjectAssessmentResponse;
import com.example.portfolioapi.dto.evm.ScheduleDeviationStatus;
import com.example.portfolioapi.dto.forecast.ForecastResponse;
import com.example.portfolioapi.entity.EarnedValueCalculation;
import com.example.portfolioapi.entity.Forecast;
import com.example.portfolioapi.entity.Portfolio;
import com.example.portfolioapi.entity.Project;
import com.example.portfolioapi.entity.Role;
import com.example.portfolioapi.entity.User;
import com.example.portfolioapi.repository.EarnedValueCalculationRepository;
import com.example.portfolioapi.repository.ForecastRepository;
import com.example.portfolioapi.repository.PortfolioRepository;
import com.example.portfolioapi.repository.ProjectRepository;
import com.example.portfolioapi.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AnalyticsServiceTest {

    private static final LocalDate REPORT_DATE = LocalDate.of(2026, 11, 30);

    @Mock private ProjectAccessService projectAccessService;
    @Mock private PortfolioRepository portfolioRepository;
    @Mock private ProjectRepository projectRepository;
    @Mock private UserRepository userRepository;
    @Mock private EarnedValueCalculationRepository calculationRepository;
    @Mock private ForecastRepository forecastRepository;
    @Mock private EarnedValueService earnedValueService;
    @Mock private ForecastService forecastService;

    private AnalyticsService service;
    private User portfolioManager;
    private User projectManager;
    private Portfolio portfolio;
    private Project projectOne;
    private Project projectTwo;

    @BeforeEach
    void setUp() {
        service = new AnalyticsService(
                projectAccessService,
                portfolioRepository,
                projectRepository,
                userRepository,
                calculationRepository,
                forecastRepository,
                earnedValueService,
                forecastService
        );

        portfolioManager = new User(
                new Role("PORTFOLIO_MANAGER", "Portfolio manager"),
                "portfolio-manager", "hash", "Portfolio Manager", "portfolio@example.com"
        );
        ReflectionTestUtils.setField(portfolioManager, "id", 10L);

        projectManager = new User(
                new Role("PROJECT_MANAGER", "Project manager"),
                "project-manager", "hash", "Project Manager", "project@example.com"
        );
        ReflectionTestUtils.setField(projectManager, "id", 20L);

        portfolio = new Portfolio(portfolioManager, "Portfolio", "Description");
        ReflectionTestUtils.setField(portfolio, "id", 100L);

        projectOne = new Project(
                portfolio, projectManager, "Project One", null,
                LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31)
        );
        ReflectionTestUtils.setField(projectOne, "id", 101L);

        projectTwo = new Project(
                portfolio, projectManager, "Project Two", null,
                LocalDate.of(2026, 2, 1), LocalDate.of(2026, 10, 31)
        );
        ReflectionTestUtils.setField(projectTwo, "id", 102L);
    }

    @Test
    void projectAnalyticsReturnsLatestCalculationAndItsForecast() {
        EarnedValueCalculation calculation = calculation(projectOne, 44L);
        EarnedValueResponse evm = evmResponse(101L);
        Forecast forecast = new Forecast(calculation);
        ReflectionTestUtils.setField(forecast, "id", 77L);
        ForecastResponse forecastResponse = forecastResponse(101L, 44L);

        when(projectAccessService.requireViewAccess(101L, "project-manager")).thenReturn(projectOne);
        when(calculationRepository.findFirstByProjectIdOrderByReportDateDesc(101L))
                .thenReturn(Optional.of(calculation));
        when(forecastRepository.findByCalculationId(44L)).thenReturn(Optional.of(forecast));
        when(earnedValueService.toResponse(calculation)).thenReturn(evm);
        when(forecastService.toResponse(forecast)).thenReturn(forecastResponse);

        ProjectAnalyticsResponse response = service.getProjectAnalytics(101L, null, "project-manager");

        assertEquals(REPORT_DATE, response.reportDate());
        assertEquals(evm, response.evm());
        assertEquals(forecastResponse, response.forecast());
        assertEquals("Project One", response.project().name());
    }

    @Test
    void projectAnalyticsReturnsNullMetricsWhenNoEvmExists() {
        when(projectAccessService.requireViewAccess(101L, "project-manager")).thenReturn(projectOne);
        when(calculationRepository.findFirstByProjectIdOrderByReportDateDesc(101L))
                .thenReturn(Optional.empty());

        ProjectAnalyticsResponse response = service.getProjectAnalytics(101L, null, "project-manager");

        assertNull(response.reportDate());
        assertNull(response.evm());
        assertNull(response.forecast());
    }

    @Test
    void portfolioAnalyticsIncludesProjectsWithoutEvmButExcludesThemFromAggregates() {
        EarnedValueCalculation calculation = calculation(projectOne, 44L);
        Forecast forecast = new Forecast(calculation);
        ReflectionTestUtils.setField(forecast, "id", 77L);

        when(userRepository.findByUsername("portfolio-manager")).thenReturn(Optional.of(portfolioManager));
        when(portfolioRepository.findById(100L)).thenReturn(Optional.of(portfolio));
        when(projectRepository.findByPortfolioId(100L)).thenReturn(List.of(projectOne, projectTwo));
        when(calculationRepository.findByProjectIdInAndReportDate(List.of(101L, 102L), REPORT_DATE))
                .thenReturn(List.of(calculation));
        when(forecastRepository.findByCalculationIdIn(List.of(44L))).thenReturn(List.of(forecast));
        when(earnedValueService.toResponse(calculation)).thenReturn(evmResponse(101L));
        when(forecastService.toResponse(forecast)).thenReturn(forecastResponse(101L, 44L));

        PortfolioAnalyticsResponse response = service.getPortfolioAnalytics(
                100L, REPORT_DATE, "portfolio-manager", null, null,
                null, false, 0, 20, null
        );

        assertEquals(2, response.summary().totalProjects());
        assertEquals(1, response.summary().projectsWithEvm());
        assertEquals(1, response.summary().projectsWithoutEvm());
        assertEquals(1, response.summary().problematicProjects());
        assertEquals(1, response.summary().projectsWithForecast());
        assertEquals(0, response.summary().projectsWithEvmWithoutForecast());
        assertEquals(new BigDecimal("1000.00"), response.summary().evm().bac());
        assertEquals(new BigDecimal("600.00"), response.summary().evm().pv());
        assertEquals(new BigDecimal("500.00"), response.summary().evm().ev());
        assertEquals(new BigDecimal("550.00"), response.summary().evm().ac());
        assertEquals(new BigDecimal("1100.00"), response.summary().forecast().eacTotal());
        assertEquals(2, response.projects().content().size());
        assertNull(response.projects().content().get(1).evm());
    }

    @Test
    void problematicOnlyFiltersProjectRowsAndRecalculatesSummaryForMatchingRows() {
        EarnedValueCalculation calculation = calculation(projectOne, 44L);

        when(userRepository.findByUsername("portfolio-manager")).thenReturn(Optional.of(portfolioManager));
        when(portfolioRepository.findById(100L)).thenReturn(Optional.of(portfolio));
        when(projectRepository.findByPortfolioId(100L)).thenReturn(List.of(projectOne, projectTwo));
        when(calculationRepository.findByProjectIdInAndReportDate(List.of(101L, 102L), REPORT_DATE))
                .thenReturn(List.of(calculation));
        when(forecastRepository.findByCalculationIdIn(List.of(44L))).thenReturn(List.of());
        when(earnedValueService.toResponse(calculation)).thenReturn(evmResponse(101L));

        PortfolioAnalyticsResponse response = service.getPortfolioAnalytics(
                100L, REPORT_DATE, "portfolio-manager", null, null,
                null, true, 0, 20, null
        );

        assertEquals(1, response.summary().totalProjects());
        assertEquals(1, response.summary().problematicProjects());
        assertEquals(1, response.projects().content().size());
        assertEquals("Project One", response.projects().content().get(0).project().name());
    }

    @Test
    void projectManagerCannotViewPortfolioAnalytics() {
        when(userRepository.findByUsername("project-manager")).thenReturn(Optional.of(projectManager));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.getPortfolioAnalytics(
                        100L, REPORT_DATE, "project-manager", null, null,
                        null, false, 0, 20, null
                )
        );

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());
    }

    private EarnedValueCalculation calculation(Project project, Long id) {
        EarnedValueCalculation calculation = new EarnedValueCalculation(project, REPORT_DATE);
        calculation.setCalculationValues(
                new BigDecimal("1000.00"),
                LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 12, 31),
                new BigDecimal("600.00"),
                new BigDecimal("500.00"),
                new BigDecimal("550.00"),
                new BigDecimal("-50.00"),
                new BigDecimal("-100.00"),
                new BigDecimal("0.9091"),
                new BigDecimal("0.8333"),
                List.of()
        );
        ReflectionTestUtils.setField(calculation, "id", id);
        return calculation;
    }

    private EarnedValueResponse evmResponse(Long projectId) {
        return new EarnedValueResponse(
                44L, projectId, REPORT_DATE,
                new BigDecimal("1000.00"),
                LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31),
                new BigDecimal("600.00"), new BigDecimal("500.00"), new BigDecimal("550.00"),
                new BigDecimal("-50.00"), new BigDecimal("-100.00"),
                new BigDecimal("0.9091"), new BigDecimal("0.8333"),
                new ProjectAssessmentResponse(
                        CostDeviationStatus.OVER_BUDGET,
                        ScheduleDeviationStatus.BEHIND_SCHEDULE,
                        IndexAssessment.BELOW_PLAN,
                        IndexAssessment.BELOW_PLAN,
                        true
                ),
                List.of()
        );
    }

    private ForecastResponse forecastResponse(Long projectId, Long calculationId) {
        return new ForecastResponse(
                77L, projectId, calculationId, REPORT_DATE,
                new BigDecimal("1000.00"), new BigDecimal("0.9091"), new BigDecimal("0.8333"),
                new BigDecimal("1100.00"), 365, 438,
                LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31),
                LocalDate.of(2027, 3, 14), List.of()
        );
    }
}
