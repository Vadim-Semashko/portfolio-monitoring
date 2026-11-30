package com.example.portfolioapi.service;

import com.example.portfolioapi.dto.evm.CalculationWarningResponse;
import com.example.portfolioapi.dto.forecast.ForecastResponse;
import com.example.portfolioapi.entity.CalculationWarning;
import com.example.portfolioapi.entity.CalculationWarningCode;
import com.example.portfolioapi.entity.EarnedValueCalculation;
import com.example.portfolioapi.entity.Forecast;
import com.example.portfolioapi.repository.EarnedValueCalculationRepository;
import com.example.portfolioapi.repository.ForecastRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

@Service
public class ForecastService {

    private static final int MONEY_SCALE = 2;
    private static final long MAX_FORECAST_DAYS = 365_000L;
    private static final BigDecimal MAX_MONEY_EXCLUSIVE = new BigDecimal("10000000000000");

    private final ProjectAccessService accessService;
    private final EarnedValueCalculationRepository calculationRepository;
    private final ForecastRepository forecastRepository;

    public ForecastService(
            ProjectAccessService accessService,
            EarnedValueCalculationRepository calculationRepository,
            ForecastRepository forecastRepository
    ) {
        this.accessService = accessService;
        this.calculationRepository = calculationRepository;
        this.forecastRepository = forecastRepository;
    }

    @Transactional
    public ForecastResponse calculateForecast(Long projectId, LocalDate reportDate, String username) {
        accessService.requireCalculationAccess(projectId, username);

        EarnedValueCalculation calculation = calculationRepository.findByProjectIdAndReportDate(projectId, reportDate)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT, "Сначала выполните расчёт EVM"));

        if (calculation.getBac() == null
                || calculation.getPlannedStartDate() == null
                || calculation.getPlannedEndDate() == null) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Исторический расчёт EVM не содержит снимок бюджета и сроков. Выполните новый расчёт EVM."
            );
        }

        BigDecimal bac = calculation.getBac();
        int plannedDuration = Math.toIntExact(
                ChronoUnit.DAYS.between(calculation.getPlannedStartDate(), calculation.getPlannedEndDate()) + 1
        );

        List<CalculationWarning> warnings = new ArrayList<>(calculation.getWarnings());
        BigDecimal eac = calculateEac(bac, calculation.getCpi(), warnings);
        Integer estimatedDuration = calculateEstimatedDuration(plannedDuration, calculation.getSpi(), warnings);

        LocalDate estimatedEndDate = null;
        if (estimatedDuration != null) {
            try {
                estimatedEndDate = calculation.getPlannedStartDate().plusDays(estimatedDuration - 1L);
            } catch (DateTimeException exception) {
                warnings.add(new CalculationWarning(
                        CalculationWarningCode.DURATION_OUT_OF_RANGE,
                        "Прогнозная дата завершения выходит за допустимый календарный диапазон.",
                        List.of()
                ));
                estimatedDuration = null;
            }
        }

        Forecast forecast = forecastRepository.findByCalculationId(calculation.getId())
                .orElseGet(() -> new Forecast(calculation));
        forecast.setForecastValues(eac, estimatedDuration, estimatedEndDate);
        forecast.setWarnings(warnings);

        Forecast saved = forecastRepository.save(forecast);
        return toResponse(saved);
    }

    private BigDecimal calculateEac(BigDecimal bac, BigDecimal cpi, List<CalculationWarning> warnings) {
        if (cpi == null || cpi.signum() <= 0) {
            warnings.add(new CalculationWarning(
                    CalculationWarningCode.EAC_UNAVAILABLE,
                    "EAC не рассчитан: индекс CPI отсутствует или не является положительным.",
                    List.of()
            ));
            return null;
        }

        BigDecimal result = bac.divide(cpi, MONEY_SCALE, RoundingMode.HALF_UP);
        if (result.compareTo(MAX_MONEY_EXCLUSIVE) >= 0) {
            warnings.add(new CalculationWarning(
                    CalculationWarningCode.EAC_OUT_OF_RANGE,
                    "EAC не сохранён: результат превышает допустимый диапазон NUMERIC(15, 2).",
                    List.of()
            ));
            return null;
        }
        return result;
    }

    private Integer calculateEstimatedDuration(
            int plannedDuration,
            BigDecimal spi,
            List<CalculationWarning> warnings
    ) {
        if (spi == null || spi.signum() <= 0) {
            warnings.add(new CalculationWarning(
                    CalculationWarningCode.DURATION_UNAVAILABLE,
                    "Прогноз продолжительности не рассчитан: индекс SPI отсутствует или не является положительным.",
                    List.of()
            ));
            return null;
        }

        BigDecimal duration = BigDecimal.valueOf(plannedDuration)
                .divide(spi, 0, RoundingMode.CEILING);
        if (duration.compareTo(BigDecimal.valueOf(MAX_FORECAST_DAYS)) > 0) {
            warnings.add(new CalculationWarning(
                    CalculationWarningCode.DURATION_OUT_OF_RANGE,
                    "Прогнозная продолжительность превышает допустимый диапазон.",
                    List.of()
            ));
            return null;
        }
        return duration.intValueExact();
    }

    @Transactional(readOnly = true)
    public List<ForecastResponse> getHistory(Long projectId, String username) {
        accessService.requireViewAccess(projectId, username);
        return forecastRepository.findHistoryByProjectId(projectId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    private ForecastResponse toResponse(Forecast forecast) {
        EarnedValueCalculation calculation = forecast.getCalculation();
        LocalDate plannedStartDate = calculation.getPlannedStartDate();
        LocalDate plannedEndDate = calculation.getPlannedEndDate();
        Integer plannedDuration = null;

        if (plannedStartDate != null && plannedEndDate != null) {
            plannedDuration = Math.toIntExact(ChronoUnit.DAYS.between(plannedStartDate, plannedEndDate) + 1);
        }

        List<CalculationWarningResponse> warnings = new ArrayList<>();
        for (CalculationWarning warning : forecast.getWarnings()) {
            warnings.add(new CalculationWarningResponse(
                    warning.code(), warning.message(), warning.affectedTaskIds()
            ));
        }

        boolean legacySnapshotIncomplete = calculation.getBac() == null
                || plannedStartDate == null
                || plannedEndDate == null;
        if (legacySnapshotIncomplete && warnings.stream().noneMatch(
                warning -> warning.code() == CalculationWarningCode.LEGACY_SNAPSHOT_INCOMPLETE
        )) {
            warnings.add(new CalculationWarningResponse(
                    CalculationWarningCode.LEGACY_SNAPSHOT_INCOMPLETE,
                    "Исторический прогноз связан с расчётом EVM без снимка бюджета и плановых дат.",
                    List.of()
            ));
        }

        return new ForecastResponse(
                forecast.getId(),
                calculation.getProject().getId(),
                calculation.getId(),
                calculation.getReportDate(),
                calculation.getBac(),
                calculation.getCpi(),
                calculation.getSpi(),
                forecast.getEac(),
                plannedDuration,
                forecast.getEstimatedDuration(),
                plannedStartDate,
                plannedEndDate,
                forecast.getEstimatedEndDate(),
                warnings
        );
    }
}
