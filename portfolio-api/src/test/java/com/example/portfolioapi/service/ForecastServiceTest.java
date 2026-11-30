package com.example.portfolioapi.service;

import com.example.portfolioapi.dto.common.PageResponse;
import com.example.portfolioapi.dto.forecast.ForecastResponse;
import com.example.portfolioapi.entity.CalculationWarningCode;
import com.example.portfolioapi.entity.EarnedValueCalculation;
import com.example.portfolioapi.entity.Forecast;
import com.example.portfolioapi.entity.Portfolio;
import com.example.portfolioapi.entity.Project;
import com.example.portfolioapi.entity.Role;
import com.example.portfolioapi.entity.User;
import com.example.portfolioapi.repository.EarnedValueCalculationRepository;
import com.example.portfolioapi.repository.ForecastRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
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
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ForecastServiceTest {

    private static final LocalDate REPORT_DATE = LocalDate.of(2026, 1, 5);

    @Mock private ProjectAccessService accessService;
    @Mock private EarnedValueService earnedValueService;
    @Mock private EarnedValueCalculationRepository calculationRepository;
    @Mock private ForecastRepository forecastRepository;

    private ForecastService service;
    private Project project;

    @BeforeEach
    void setUp() {
        service = new ForecastService(
                accessService, earnedValueService, calculationRepository, forecastRepository
        );
        User portfolioManager = new User(
                new Role("PORTFOLIO_MANAGER", "Portfolio manager"),
                "portfolio-manager", "password-hash", "Portfolio Manager", "portfolio@example.com"
        );
        User projectManager = new User(
                new Role("PROJECT_MANAGER", "Project manager"),
                "project-manager", "password-hash", "Project Manager", "project@example.com"
        );
        project = new Project(
                new Portfolio(portfolioManager, "Portfolio", null), projectManager,
                "Project", null, LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31)
        );
        ReflectionTestUtils.setField(project, "id", 5L);
    }

    @Test
    void recalculatesEvmBeforeCalculatingForecast() {
        EarnedValueCalculation calculation = calculation(
                new BigDecimal("1000.00"),
                new BigDecimal("2.0000"),
                new BigDecimal("0.5000")
        );
        when(calculationRepository.findByProjectIdAndReportDate(5L, REPORT_DATE))
                .thenReturn(Optional.of(calculation));
        when(forecastRepository.findByCalculationId(44L)).thenReturn(Optional.empty());
        when(forecastRepository.save(any(Forecast.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ForecastResponse response = service.calculateForecast(5L, REPORT_DATE, "project-manager");

        verify(earnedValueService).calculate(5L, REPORT_DATE, "project-manager");
        assertEquals(new BigDecimal("1000.00"), response.bac());
        assertEquals(new BigDecimal("500.00"), response.eac());
        assertEquals(10, response.plannedDuration());
        assertEquals(20, response.estimatedDuration());
        assertEquals(LocalDate.of(2026, 1, 20), response.estimatedEndDate());
        assertTrue(response.warnings().isEmpty());
    }

    @Test
    void unavailableIndicesProduceForecastWarningsInsteadOfFailing() {
        EarnedValueCalculation calculation = calculation(
                new BigDecimal("1000.00"), null, null
        );
        when(calculationRepository.findByProjectIdAndReportDate(5L, REPORT_DATE))
                .thenReturn(Optional.of(calculation));
        when(forecastRepository.findByCalculationId(44L)).thenReturn(Optional.empty());
        when(forecastRepository.save(any(Forecast.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ForecastResponse response = service.calculateForecast(5L, REPORT_DATE, "project-manager");

        verify(earnedValueService).calculate(5L, REPORT_DATE, "project-manager");
        assertNull(response.eac());
        assertNull(response.estimatedDuration());
        assertTrue(response.warnings().stream().anyMatch(w -> w.code() == CalculationWarningCode.EAC_UNAVAILABLE));
        assertTrue(response.warnings().stream().anyMatch(w -> w.code() == CalculationWarningCode.DURATION_UNAVAILABLE));
    }

    @Test
    void freshEvmRecalculationRepairsLegacySnapshotBeforeForecasting() {
        EarnedValueCalculation legacy = new EarnedValueCalculation(project, REPORT_DATE);
        legacy.setCalculationValues(
                null, null, null,
                new BigDecimal("100.00"), new BigDecimal("80.00"), new BigDecimal("90.00"),
                new BigDecimal("-10.00"), new BigDecimal("-20.00"), new BigDecimal("0.8889"),
                new BigDecimal("0.8000"), List.of()
        );
        ReflectionTestUtils.setField(legacy, "id", 44L);

        when(earnedValueService.calculate(5L, REPORT_DATE, "project-manager"))
                .thenAnswer(invocation -> {
                    legacy.setCalculationValues(
                            new BigDecimal("1000.00"),
                            LocalDate.of(2026, 1, 1),
                            LocalDate.of(2026, 1, 10),
                            new BigDecimal("100.00"),
                            new BigDecimal("80.00"),
                            new BigDecimal("90.00"),
                            new BigDecimal("-10.00"),
                            new BigDecimal("-20.00"),
                            new BigDecimal("0.8889"),
                            new BigDecimal("0.8000"),
                            List.of()
                    );
                    return null;
                });
        when(calculationRepository.findByProjectIdAndReportDate(5L, REPORT_DATE))
                .thenReturn(Optional.of(legacy));
        when(forecastRepository.findByCalculationId(44L)).thenReturn(Optional.empty());
        when(forecastRepository.save(any(Forecast.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ForecastResponse response = service.calculateForecast(5L, REPORT_DATE, "project-manager");

        assertEquals(new BigDecimal("1000.00"), response.bac());
        assertEquals(new BigDecimal("1124.99"), response.eac());
        assertEquals(LocalDate.of(2026, 1, 13), response.estimatedEndDate());
    }

    @Test
    void historyReturnsPageAndChecksViewAccess() {
        EarnedValueCalculation calculation = calculation(
                new BigDecimal("1000.00"), new BigDecimal("1.0000"), new BigDecimal("1.0000")
        );
        Forecast forecast = new Forecast(calculation);
        forecast.setForecastValues(new BigDecimal("1000.00"), 10, LocalDate.of(2026, 1, 10));
        ReflectionTestUtils.setField(forecast, "id", 77L);
        when(accessService.requireViewAccess(5L, "project-manager")).thenReturn(project);
        when(forecastRepository.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(forecast)));

        PageResponse<ForecastResponse> response = service.getHistory(
                5L, "project-manager", REPORT_DATE, REPORT_DATE, 0, 20, null
        );

        assertEquals(1, response.totalElements());
        assertEquals(77L, response.content().get(0).id());
        assertEquals(REPORT_DATE, response.content().get(0).reportDate());
    }

    @Test
    void historyRequiresBothDateBounds() {
        when(accessService.requireViewAccess(5L, "project-manager")).thenReturn(project);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.getHistory(5L, "project-manager", REPORT_DATE, null, 0, 20, null)
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
    }

    private EarnedValueCalculation calculation(BigDecimal bac, BigDecimal cpi, BigDecimal spi) {
        EarnedValueCalculation calculation = new EarnedValueCalculation(project, REPORT_DATE);
        calculation.setCalculationValues(
                bac,
                LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 1, 10),
                new BigDecimal("100.00"),
                new BigDecimal("80.00"),
                new BigDecimal("90.00"),
                new BigDecimal("-10.00"),
                new BigDecimal("-20.00"),
                cpi,
                spi,
                List.of()
        );
        ReflectionTestUtils.setField(calculation, "id", 44L);
        return calculation;
    }
}
