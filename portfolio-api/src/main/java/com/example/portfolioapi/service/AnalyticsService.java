package com.example.portfolioapi.service;

import com.example.portfolioapi.dto.analytics.PortfolioAnalyticsResponse;
import com.example.portfolioapi.dto.analytics.PortfolioAnalyticsSummaryResponse;
import com.example.portfolioapi.dto.analytics.PortfolioEvmSummaryResponse;
import com.example.portfolioapi.dto.analytics.PortfolioForecastSummaryResponse;
import com.example.portfolioapi.dto.analytics.ProjectAnalyticsResponse;
import com.example.portfolioapi.dto.common.PageResponse;
import com.example.portfolioapi.dto.evm.EarnedValueResponse;
import com.example.portfolioapi.dto.portfolio.PortfolioResponse;
import com.example.portfolioapi.dto.project.ProjectResponse;
import com.example.portfolioapi.entity.EarnedValueCalculation;
import com.example.portfolioapi.entity.Forecast;
import com.example.portfolioapi.entity.Portfolio;
import com.example.portfolioapi.entity.Project;
import com.example.portfolioapi.entity.ProjectStatus;
import com.example.portfolioapi.entity.User;
import com.example.portfolioapi.repository.EarnedValueCalculationRepository;
import com.example.portfolioapi.repository.ForecastRepository;
import com.example.portfolioapi.repository.PortfolioRepository;
import com.example.portfolioapi.repository.ProjectRepository;
import com.example.portfolioapi.repository.UserRepository;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Service
public class AnalyticsService {

    private static final int MONEY_SCALE = 2;
    private static final int INDEX_SCALE = 4;
    private static final String PORTFOLIO_MANAGER = "PORTFOLIO_MANAGER";

    private final ProjectAccessService projectAccessService;
    private final PortfolioRepository portfolioRepository;
    private final ProjectRepository projectRepository;
    private final UserRepository userRepository;
    private final EarnedValueCalculationRepository calculationRepository;
    private final ForecastRepository forecastRepository;
    private final EarnedValueService earnedValueService;
    private final ForecastService forecastService;

    public AnalyticsService(
            ProjectAccessService projectAccessService,
            PortfolioRepository portfolioRepository,
            ProjectRepository projectRepository,
            UserRepository userRepository,
            EarnedValueCalculationRepository calculationRepository,
            ForecastRepository forecastRepository,
            EarnedValueService earnedValueService,
            ForecastService forecastService
    ) {
        this.projectAccessService = projectAccessService;
        this.portfolioRepository = portfolioRepository;
        this.projectRepository = projectRepository;
        this.userRepository = userRepository;
        this.calculationRepository = calculationRepository;
        this.forecastRepository = forecastRepository;
        this.earnedValueService = earnedValueService;
        this.forecastService = forecastService;
    }

    @Transactional(readOnly = true)
    public ProjectAnalyticsResponse getProjectAnalytics(
            Long projectId,
            LocalDate requestedReportDate,
            String username
    ) {
        Project project = projectAccessService.requireViewAccess(projectId, username);

        EarnedValueCalculation calculation = requestedReportDate == null
                ? calculationRepository.findFirstByProjectIdOrderByReportDateDesc(projectId).orElse(null)
                : calculationRepository.findByProjectIdAndReportDate(projectId, requestedReportDate).orElse(null);

        if (calculation == null) {
            return new ProjectAnalyticsResponse(toProjectResponse(project), requestedReportDate, null, null);
        }

        Forecast forecast = forecastRepository.findByCalculationId(calculation.getId()).orElse(null);
        return toProjectAnalytics(project, calculation, forecast, calculation.getReportDate());
    }

    @Transactional(readOnly = true)
    public PortfolioAnalyticsResponse getPortfolioAnalytics(
            Long portfolioId,
            LocalDate reportDate,
            String username,
            String search,
            Long managerId,
            ProjectStatus projectStatus,
            boolean problematicOnly,
            int page,
            int size,
            List<String> sort
    ) {
        if (reportDate == null) {
            throw badRequest("Отчётная дата обязательна");
        }
        User user = getActiveUser(username);
        requirePortfolioManager(user);

        Portfolio portfolio = portfolioRepository.findById(portfolioId)
                .orElseThrow(() -> notFound("Портфель не найден"));
        if (!portfolio.getManager().getId().equals(user.getId())) {
            throw notFound("Портфель не найден");
        }

        List<Project> portfolioProjects = projectRepository.findByPortfolioId(portfolioId);
        List<Long> projectIds = portfolioProjects.stream().map(Project::getId).toList();

        Map<Long, EarnedValueCalculation> calculationsByProject = new HashMap<>();
        if (!projectIds.isEmpty()) {
            for (EarnedValueCalculation calculation :
                    calculationRepository.findByProjectIdInAndReportDate(projectIds, reportDate)) {
                calculationsByProject.put(calculation.getProject().getId(), calculation);
            }
        }

        Collection<Long> calculationIds = calculationsByProject.values().stream()
                .map(EarnedValueCalculation::getId)
                .toList();
        Map<Long, Forecast> forecastsByCalculation = new HashMap<>();
        if (!calculationIds.isEmpty()) {
            for (Forecast forecast : forecastRepository.findByCalculationIdIn(calculationIds)) {
                forecastsByCalculation.put(forecast.getCalculation().getId(), forecast);
            }
        }

        List<ProjectAnalyticsResponse> matchingProjects = new ArrayList<>();
        String normalizedSearch = search == null ? "" : search.trim().toLowerCase(Locale.ROOT);

        for (Project project : portfolioProjects) {
            EarnedValueCalculation calculation = calculationsByProject.get(project.getId());
            Forecast forecast = calculation == null
                    ? null
                    : forecastsByCalculation.get(calculation.getId());

            ProjectAnalyticsResponse analytics = toProjectAnalytics(
                    project, calculation, forecast, reportDate
            );

            if (!normalizedSearch.isEmpty()
                    && !project.getName().toLowerCase(Locale.ROOT).contains(normalizedSearch)) {
                continue;
            }
            if (managerId != null && !managerId.equals(project.getManager().getId())) {
                continue;
            }
            if (projectStatus != null && project.getStatus() != projectStatus) {
                continue;
            }
            if (problematicOnly && !isProblematic(analytics)) {
                continue;
            }
            matchingProjects.add(analytics);
        }

        Pageable pageable = HistoryPageSupport.pageable(
                page,
                size,
                sort,
                "name",
                Set.of("name", "managerName", "status", "startDate", "endDate",
                        "reportDate", "cpi", "spi", "cv", "sv", "eac", "id"),
                Sort.Direction.ASC
        );

        matchingProjects.sort(buildComparator(pageable.getSort()));
        int fromIndex = Math.min(Math.toIntExact(Math.min((long) page * size, Integer.MAX_VALUE)),
                matchingProjects.size());
        int toIndex = Math.min(fromIndex + size, matchingProjects.size());
        List<ProjectAnalyticsResponse> content = matchingProjects.subList(fromIndex, toIndex);

        PortfolioAnalyticsSummaryResponse summary = summarize(matchingProjects);
        PageImpl<ProjectAnalyticsResponse> resultPage = new PageImpl<>(
                content, PageRequest.of(page, size), matchingProjects.size()
        );

        return new PortfolioAnalyticsResponse(
                toPortfolioResponse(portfolio),
                reportDate,
                summary,
                PageResponse.from(resultPage)
        );
    }

    private PortfolioAnalyticsSummaryResponse summarize(List<ProjectAnalyticsResponse> projects) {
        List<ProjectAnalyticsResponse> withEvm = projects.stream()
                .filter(project -> project.evm() != null)
                .toList();
        List<ProjectAnalyticsResponse> withForecast = projects.stream()
                .filter(project -> project.forecast() != null)
                .toList();

        int problematic = (int) withEvm.stream().filter(this::isProblematic).count();
        int evmWithoutForecast = (int) withEvm.stream()
                .filter(project -> project.forecast() == null)
                .count();

        PortfolioEvmSummaryResponse evmSummary = withEvm.isEmpty()
                ? null
                : aggregateEvm(withEvm);

        PortfolioForecastSummaryResponse forecastSummary = withForecast.isEmpty()
                ? null
                : aggregateForecasts(withForecast);

        return new PortfolioAnalyticsSummaryResponse(
                projects.size(),
                withEvm.size(),
                projects.size() - withEvm.size(),
                problematic,
                withForecast.size(),
                evmWithoutForecast,
                evmSummary,
                forecastSummary
        );
    }

    private PortfolioEvmSummaryResponse aggregateEvm(List<ProjectAnalyticsResponse> projects) {
        BigDecimal bac = BigDecimal.ZERO;
        BigDecimal pv = BigDecimal.ZERO;
        BigDecimal ev = BigDecimal.ZERO;
        BigDecimal ac = BigDecimal.ZERO;
        BigDecimal cv = BigDecimal.ZERO;
        BigDecimal sv = BigDecimal.ZERO;
        boolean completeBac = true;

        for (ProjectAnalyticsResponse project : projects) {
            EarnedValueResponse value = project.evm();
            if (value.bac() == null) {
                completeBac = false;
            } else {
                bac = bac.add(value.bac());
            }
            pv = pv.add(value.pv());
            ev = ev.add(value.ev());
            ac = ac.add(value.ac());
            cv = cv.add(value.cv());
            sv = sv.add(value.sv());
        }

        pv = pv.setScale(MONEY_SCALE, RoundingMode.HALF_UP);
        ev = ev.setScale(MONEY_SCALE, RoundingMode.HALF_UP);
        ac = ac.setScale(MONEY_SCALE, RoundingMode.HALF_UP);
        cv = cv.setScale(MONEY_SCALE, RoundingMode.HALF_UP);
        sv = sv.setScale(MONEY_SCALE, RoundingMode.HALF_UP);
        if (completeBac) {
            bac = bac.setScale(MONEY_SCALE, RoundingMode.HALF_UP);
        } else {
            bac = null;
        }

        return new PortfolioEvmSummaryResponse(
                bac,
                pv,
                ev,
                ac,
                cv,
                sv,
                safeRatio(ev, ac),
                safeRatio(ev, pv)
        );
    }

    private PortfolioForecastSummaryResponse aggregateForecasts(List<ProjectAnalyticsResponse> projects) {
        BigDecimal total = BigDecimal.ZERO;
        boolean hasEac = false;
        for (ProjectAnalyticsResponse project : projects) {
            BigDecimal eac = project.forecast().eac();
            if (eac != null) {
                total = total.add(eac);
                hasEac = true;
            }
        }
        return new PortfolioForecastSummaryResponse(
                hasEac ? total.setScale(MONEY_SCALE, RoundingMode.HALF_UP) : null
        );
    }

    private BigDecimal safeRatio(BigDecimal numerator, BigDecimal denominator) {
        if (denominator.signum() == 0) {
            return null;
        }
        return numerator.divide(denominator, INDEX_SCALE, RoundingMode.HALF_UP);
    }

    private boolean isProblematic(ProjectAnalyticsResponse analytics) {
        return analytics.evm() != null
                && analytics.evm().assessment() != null
                && analytics.evm().assessment().problematic();
    }

    private ProjectAnalyticsResponse toProjectAnalytics(
            Project project,
            EarnedValueCalculation calculation,
            Forecast forecast,
            LocalDate reportDate
    ) {
        return new ProjectAnalyticsResponse(
                toProjectResponse(project),
                reportDate,
                calculation == null ? null : earnedValueService.toResponse(calculation),
                forecast == null ? null : forecastService.toResponse(forecast)
        );
    }

    private ProjectResponse toProjectResponse(Project project) {
        return new ProjectResponse(
                project.getId(),
                project.getPortfolio().getId(),
                project.getPortfolio().getName(),
                project.getManager().getId(),
                project.getManager().getFullName(),
                project.getName(),
                project.getDescription(),
                project.getStartDate(),
                project.getEndDate(),
                project.getStatus()
        );
    }

    private PortfolioResponse toPortfolioResponse(Portfolio portfolio) {
        return new PortfolioResponse(
                portfolio.getId(),
                portfolio.getManager().getId(),
                portfolio.getManager().getFullName(),
                portfolio.getName(),
                portfolio.getDescription(),
                portfolio.getCreatedAt()
        );
    }

    private User getActiveUser(String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Пользователь не найден"));
        if (!user.isActive()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Учётная запись неактивна");
        }
        return user;
    }

    private void requirePortfolioManager(User user) {
        if (!PORTFOLIO_MANAGER.equals(user.getRole().getName())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Операция доступна только руководителю портфеля"
            );
        }
    }

    private Comparator<ProjectAnalyticsResponse> buildComparator(Sort sort) {
        Comparator<ProjectAnalyticsResponse> result = null;
        for (Sort.Order order : sort) {
            Comparator<ProjectAnalyticsResponse> next = comparatorFor(order);
            result = result == null ? next : result.thenComparing(next);
        }
        return result == null
                ? Comparator.comparing(response -> response.project().name(), String.CASE_INSENSITIVE_ORDER)
                : result;
    }

    private Comparator<ProjectAnalyticsResponse> comparatorFor(Sort.Order order) {
        return switch (order.getProperty()) {
            case "name" -> Comparator.comparing(
                    response -> response.project().name(),
                    nullsLast(order)
            );
            case "managerName" -> Comparator.comparing(
                    response -> response.project().managerName(),
                    nullsLast(order)
            );
            case "status" -> Comparator.comparing(
                    response -> response.project().status(),
                    nullsLast(order)
            );
            case "startDate" -> Comparator.comparing(
                    response -> response.project().startDate(),
                    nullsLast(order)
            );
            case "endDate" -> Comparator.comparing(
                    response -> response.project().endDate(),
                    nullsLast(order)
            );
            case "reportDate" -> Comparator.comparing(
                    ProjectAnalyticsResponse::reportDate,
                    nullsLast(order)
            );
            case "cpi" -> Comparator.comparing(
                    response -> response.evm() == null ? null : response.evm().cpi(),
                    nullsLast(order)
            );
            case "spi" -> Comparator.comparing(
                    response -> response.evm() == null ? null : response.evm().spi(),
                    nullsLast(order)
            );
            case "cv" -> Comparator.comparing(
                    response -> response.evm() == null ? null : response.evm().cv(),
                    nullsLast(order)
            );
            case "sv" -> Comparator.comparing(
                    response -> response.evm() == null ? null : response.evm().sv(),
                    nullsLast(order)
            );
            case "eac" -> Comparator.comparing(
                    response -> response.forecast() == null ? null : response.forecast().eac(),
                    nullsLast(order)
            );
            case "id" -> Comparator.comparing(
                    response -> response.project().id(),
                    nullsLast(order)
            );
            default -> throw badRequest("Недопустимое поле сортировки");
        };
    }

    private <T extends Comparable<? super T>> Comparator<T> nullsLast(Sort.Order order) {
        Comparator<T> comparator = Comparator.naturalOrder();
        if (order.isDescending()) {
            comparator = comparator.reversed();
        }
        return Comparator.nullsLast(comparator);
    }

    private ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }

    private ResponseStatusException notFound(String message) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, message);
    }
}
