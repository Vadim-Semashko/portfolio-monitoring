package com.example.portfolioapi.service;

import com.example.portfolioapi.dto.common.PageResponse;
import com.example.portfolioapi.dto.evm.CalculationWarningResponse;
import com.example.portfolioapi.dto.evm.CostDeviationStatus;
import com.example.portfolioapi.dto.evm.EarnedValueResponse;
import com.example.portfolioapi.dto.evm.IndexAssessment;
import com.example.portfolioapi.dto.evm.ProjectAssessmentResponse;
import com.example.portfolioapi.dto.evm.ScheduleDeviationStatus;
import com.example.portfolioapi.entity.CalculationWarning;
import com.example.portfolioapi.entity.CalculationWarningCode;
import com.example.portfolioapi.entity.EarnedValueCalculation;
import com.example.portfolioapi.entity.Project;
import com.example.portfolioapi.entity.ProjectPlan;
import com.example.portfolioapi.entity.Task;
import com.example.portfolioapi.entity.TaskProgress;
import com.example.portfolioapi.repository.ActualCostRepository;
import com.example.portfolioapi.repository.EarnedValueCalculationRepository;
import com.example.portfolioapi.repository.ProjectPlanRepository;
import com.example.portfolioapi.repository.TaskProgressRepository;
import com.example.portfolioapi.repository.TaskRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class EarnedValueService {

    private static final int MONEY_SCALE = 2;
    private static final int INDEX_SCALE = 4;
    private static final BigDecimal MAX_INDEX = new BigDecimal("99999999.9999");

    private final ProjectAccessService accessService;
    private final ProjectPlanRepository planRepository;
    private final TaskRepository taskRepository;
    private final TaskProgressRepository progressRepository;
    private final ActualCostRepository costRepository;
    private final EarnedValueCalculationRepository calculationRepository;

    public EarnedValueService(
            ProjectAccessService accessService,
            ProjectPlanRepository planRepository,
            TaskRepository taskRepository,
            TaskProgressRepository progressRepository,
            ActualCostRepository costRepository,
            EarnedValueCalculationRepository calculationRepository
    ) {
        this.accessService = accessService;
        this.planRepository = planRepository;
        this.taskRepository = taskRepository;
        this.progressRepository = progressRepository;
        this.costRepository = costRepository;
        this.calculationRepository = calculationRepository;
    }

    @Transactional
    public EarnedValueResponse calculate(Long projectId, LocalDate reportDate, String username) {
        // This also locks the project, serializing the calculation with plan/fact updates and cancellation.
        Project project = accessService.requireCalculationAccess(projectId, username);

        if (reportDate == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Отчётная дата обязательна");
        }
        if (reportDate.isBefore(project.getStartDate())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Отчётная дата раньше начала проекта");
        }
        if (reportDate.isAfter(LocalDate.now())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Нельзя рассчитывать фактические показатели на будущую дату"
            );
        }

        ProjectPlan plan = planRepository.findByProjectId(projectId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "План проекта не найден"));
        List<Task> tasks = taskRepository.findByPlanId(plan.getId());

        if (tasks.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "В плане проекта отсутствуют работы");
        }

        Map<Long, TaskProgress> latestProgressByTaskId = latestProgressByTask(projectId, reportDate);
        List<Long> tasksWithoutProgress = tasks.stream()
                .filter(task -> !latestProgressByTaskId.containsKey(task.getId()))
                .map(Task::getId)
                .sorted(Comparator.naturalOrder())
                .toList();

        BigDecimal pv = BigDecimal.ZERO;
        BigDecimal ev = BigDecimal.ZERO;
        for (Task task : tasks) {
            pv = pv.add(calculateTaskPv(task, reportDate));
            ev = ev.add(calculateTaskEv(task, latestProgressByTaskId.get(task.getId())));
        }

        BigDecimal ac = costRepository.sumCostsByProjectAndDate(projectId, reportDate);
        if (ac == null) {
            ac = BigDecimal.ZERO;
        }

        pv = roundMoney(pv);
        ev = roundMoney(ev);
        ac = roundMoney(ac);

        BigDecimal cv = roundMoney(ev.subtract(ac));
        BigDecimal sv = roundMoney(ev.subtract(pv));

        List<CalculationWarning> warnings = new ArrayList<>();
        if (!tasksWithoutProgress.isEmpty()) {
            warnings.add(new CalculationWarning(
                    CalculationWarningCode.MISSING_PROGRESS_DATA,
                    "Для некоторых работ отсутствует запись выполнения на отчётную дату или раньше. Для расчёта принято 0%.",
                    tasksWithoutProgress
            ));
        }

        BigDecimal cpi = safeDivide(ev, ac, CalculationWarningCode.CPI_UNDEFINED_ZERO_AC,
                "CPI не рассчитан: фактическая стоимость AC равна нулю.", warnings);
        BigDecimal spi = safeDivide(ev, pv, CalculationWarningCode.SPI_UNDEFINED_ZERO_PV,
                "SPI не рассчитан: плановый объём PV равен нулю.", warnings);

        EarnedValueCalculation calculation = calculationRepository
                .findByProjectIdAndReportDate(projectId, reportDate)
                .orElseGet(() -> new EarnedValueCalculation(project, reportDate));

        calculation.setCalculationValues(
                plan.getBudget(),
                plan.getPlannedStartDate(),
                plan.getPlannedEndDate(),
                pv,
                ev,
                ac,
                cv,
                sv,
                cpi,
                spi,
                warnings
        );

        EarnedValueCalculation saved = calculationRepository.save(calculation);
        return toResponse(saved);
    }

    private Map<Long, TaskProgress> latestProgressByTask(Long projectId, LocalDate reportDate) {
        Map<Long, TaskProgress> result = new HashMap<>();
        for (TaskProgress progress : progressRepository.findLatestByProjectIdAndReportDate(projectId, reportDate)) {
            result.put(progress.getTask().getId(), progress);
        }
        return result;
    }

    private BigDecimal calculateTaskPv(Task task, LocalDate reportDate) {
        LocalDate start = task.getPlannedStartDate();
        LocalDate end = task.getPlannedEndDate();

        if (reportDate.isBefore(start)) {
            return BigDecimal.ZERO;
        }
        if (!reportDate.isBefore(end)) {
            return task.getPlannedCost();
        }

        long totalDays = ChronoUnit.DAYS.between(start, end) + 1;
        long elapsedDays = ChronoUnit.DAYS.between(start, reportDate) + 1;

        return task.getPlannedCost()
                .multiply(BigDecimal.valueOf(elapsedDays))
                .divide(BigDecimal.valueOf(totalDays), MONEY_SCALE, RoundingMode.HALF_UP);
    }

    private BigDecimal calculateTaskEv(Task task, TaskProgress progress) {
        BigDecimal completion = progress == null ? BigDecimal.ZERO : progress.getCompletionPercent();
        return task.getPlannedCost()
                .multiply(completion)
                .divide(BigDecimal.valueOf(100), MONEY_SCALE, RoundingMode.HALF_UP);
    }

    private BigDecimal safeDivide(
            BigDecimal numerator,
            BigDecimal denominator,
            CalculationWarningCode zeroDenominatorCode,
            String zeroDenominatorMessage,
            List<CalculationWarning> warnings
    ) {
        if (denominator.signum() == 0) {
            warnings.add(new CalculationWarning(zeroDenominatorCode, zeroDenominatorMessage, List.of()));
            return null;
        }

        BigDecimal result = numerator.divide(denominator, INDEX_SCALE, RoundingMode.HALF_UP);
        if (result.compareTo(MAX_INDEX) > 0) {
            warnings.add(new CalculationWarning(
                    CalculationWarningCode.INDEX_OUT_OF_RANGE,
                    "Индекс эффективности не сохранён: результат превышает допустимый диапазон NUMERIC(12, 4).",
                    List.of()
            ));
            return null;
        }
        return result;
    }

    private BigDecimal roundMoney(BigDecimal value) {
        return value.setScale(MONEY_SCALE, RoundingMode.HALF_UP);
    }

    @Transactional(readOnly = true)
    public PageResponse<EarnedValueResponse> getHistory(
            Long projectId,
            String username,
            LocalDate fromDate,
            LocalDate toDate,
            int page,
            int size,
            List<String> sort
    ) {
        accessService.requireViewAccess(projectId, username);
        HistoryPageSupport.validateDates(fromDate, toDate);

        Pageable pageable = HistoryPageSupport.pageable(
                page,
                size,
                sort,
                "reportDate",
                Set.of("reportDate", "pv", "ev", "ac", "cv", "sv", "cpi", "spi", "id"),
                Sort.Direction.DESC
        );

        Specification<EarnedValueCalculation> specification = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("project").get("id"), projectId));
            if (fromDate != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.<LocalDate>get("reportDate"), fromDate));
                predicates.add(cb.lessThanOrEqualTo(root.<LocalDate>get("reportDate"), toDate));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Page<EarnedValueResponse> result = calculationRepository.findAll(specification, pageable)
                .map(this::toResponse);
        return PageResponse.from(result);
    }

    private EarnedValueResponse toResponse(EarnedValueCalculation calculation) {
        List<CalculationWarningResponse> warnings = new ArrayList<>();
        for (CalculationWarning warning : calculation.getWarnings()) {
            warnings.add(new CalculationWarningResponse(
                    warning.code(), warning.message(), warning.affectedTaskIds()
            ));
        }

        boolean legacySnapshotIncomplete = calculation.getBac() == null
                || calculation.getPlannedStartDate() == null
                || calculation.getPlannedEndDate() == null;
        if (legacySnapshotIncomplete && warnings.stream().noneMatch(
                warning -> warning.code() == CalculationWarningCode.LEGACY_SNAPSHOT_INCOMPLETE
        )) {
            warnings.add(new CalculationWarningResponse(
                    CalculationWarningCode.LEGACY_SNAPSHOT_INCOMPLETE,
                    "Историческая запись создана до сохранения снимка бюджета и плановых дат. Эти значения не восстанавливаются из текущего плана.",
                    List.of()
            ));
        }

        return new EarnedValueResponse(
                calculation.getId(),
                calculation.getProject().getId(),
                calculation.getReportDate(),
                calculation.getBac(),
                calculation.getPlannedStartDate(),
                calculation.getPlannedEndDate(),
                calculation.getPv(),
                calculation.getEv(),
                calculation.getAc(),
                calculation.getCv(),
                calculation.getSv(),
                calculation.getCpi(),
                calculation.getSpi(),
                assess(calculation),
                warnings
        );
    }

    private ProjectAssessmentResponse assess(EarnedValueCalculation calculation) {
        CostDeviationStatus costDeviation = calculation.getCv().signum() > 0
                ? CostDeviationStatus.UNDER_BUDGET
                : calculation.getCv().signum() < 0
                ? CostDeviationStatus.OVER_BUDGET
                : CostDeviationStatus.ON_BUDGET;

        ScheduleDeviationStatus scheduleDeviation = calculation.getSv().signum() > 0
                ? ScheduleDeviationStatus.AHEAD_OF_SCHEDULE
                : calculation.getSv().signum() < 0
                ? ScheduleDeviationStatus.BEHIND_SCHEDULE
                : ScheduleDeviationStatus.ON_SCHEDULE;

        IndexAssessment cpiAssessment = assessIndex(calculation.getCpi());
        IndexAssessment spiAssessment = assessIndex(calculation.getSpi());
        boolean problematic = costDeviation == CostDeviationStatus.OVER_BUDGET
                || scheduleDeviation == ScheduleDeviationStatus.BEHIND_SCHEDULE;

        return new ProjectAssessmentResponse(
                costDeviation, scheduleDeviation, cpiAssessment, spiAssessment, problematic
        );
    }

    private IndexAssessment assessIndex(BigDecimal value) {
        if (value == null) {
            return IndexAssessment.UNAVAILABLE;
        }
        int comparison = value.compareTo(BigDecimal.ONE);
        if (comparison > 0) {
            return IndexAssessment.ABOVE_PLAN;
        }
        if (comparison < 0) {
            return IndexAssessment.BELOW_PLAN;
        }
        return IndexAssessment.ON_PLAN;
    }
}
