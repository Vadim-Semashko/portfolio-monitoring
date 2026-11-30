package com.example.portfolioapi.service;

import com.example.portfolioapi.entity.CalculationWarningCode;
import com.example.portfolioapi.dto.forecast.ForecastResponse;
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
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ForecastServiceTest {

    private static final LocalDate REPORT_DATE = LocalDate.of(2026, 1, 5);

    @Mock private ProjectAccessService accessService;
    @Mock private EarnedValueCalculationRepository calculationRepository;
    @Mock private ForecastRepository forecastRepository;

    private ForecastService service;
    private Project project;

    @BeforeEach
    void setUp() {
        service = new ForecastService(accessService, calculationRepository, forecastRepository);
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
    void calculatesForecastUsingEvmSnapshot() {
        EarnedValueCalculation calculation = calculation(
                new BigDecimal("1000.00"),
                new BigDecimal("2.0000"),
                new BigDecimal("0.5000")
        );
        when(accessService.requireCalculationAccess(5L, "project-manager")).thenReturn(project);
        when(calculationRepository.findByProjectIdAndReportDate(5L, REPORT_DATE))
                .thenReturn(Optional.of(calculation));
        when(forecastRepository.findByCalculationId(44L)).thenReturn(Optional.empty());
        when(forecastRepository.save(any(Forecast.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ForecastResponse response = service.calculateForecast(5L, REPORT_DATE, "project-manager");

        assertEquals(new BigDecimal("1000.00"), response.bac());
        assertEquals(new BigDecimal("500.00"), response.eac());
        assertEquals(10, response.plannedDuration());
        assertEquals(20, response.estimatedDuration());
        assertEquals(LocalDate.of(2026, 1, 1), response.plannedStartDate());
        assertEquals(LocalDate.of(2026, 1, 10), response.plannedEndDate());
        assertEquals(LocalDate.of(2026, 1, 20), response.estimatedEndDate());
        assertTrue(response.warnings().isEmpty());
    }

    @Test
    void unavailableIndicesProduceForecastWarningsInsteadOfFailing() {
        EarnedValueCalculation calculation = calculation(
                new BigDecimal("1000.00"), null, null
        );
        when(accessService.requireCalculationAccess(5L, "project-manager")).thenReturn(project);
        when(calculationRepository.findByProjectIdAndReportDate(5L, REPORT_DATE))
                .thenReturn(Optional.of(calculation));
        when(forecastRepository.findByCalculationId(44L)).thenReturn(Optional.empty());
        when(forecastRepository.save(any(Forecast.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ForecastResponse response = service.calculateForecast(5L, REPORT_DATE, "project-manager");

        assertNull(response.eac());
        assertNull(response.estimatedDuration());
        assertTrue(response.warnings().stream().anyMatch(w -> w.code() == CalculationWarningCode.EAC_UNAVAILABLE));
        assertTrue(response.warnings().stream().anyMatch(w -> w.code() == CalculationWarningCode.DURATION_UNAVAILABLE));
    }

    @Test
    void legacyEvmWithoutSnapshotCannotBeUsedForNewForecast() {
        EarnedValueCalculation calculation = new EarnedValueCalculation(project, REPORT_DATE);
        calculation.setCalculationValues(
                null, null, null,
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                BigDecimal.ZERO, BigDecimal.ZERO, null, null, List.of()
        );
        ReflectionTestUtils.setField(calculation, "id", 44L);

        when(accessService.requireCalculationAccess(5L, "project-manager")).thenReturn(project);
        when(calculationRepository.findByProjectIdAndReportDate(5L, REPORT_DATE))
                .thenReturn(Optional.of(calculation));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.calculateForecast(5L, REPORT_DATE, "project-manager")
        );
        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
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
