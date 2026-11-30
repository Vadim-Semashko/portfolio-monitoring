package com.example.portfolioapi.service;

import com.example.portfolioapi.dto.common.PageResponse;
import com.example.portfolioapi.entity.CalculationWarningCode;
import com.example.portfolioapi.dto.evm.CostDeviationStatus;
import com.example.portfolioapi.dto.evm.EarnedValueResponse;
import com.example.portfolioapi.dto.evm.IndexAssessment;
import com.example.portfolioapi.dto.evm.ScheduleDeviationStatus;
import com.example.portfolioapi.entity.EarnedValueCalculation;
import com.example.portfolioapi.entity.Portfolio;
import com.example.portfolioapi.entity.Project;
import com.example.portfolioapi.entity.ProjectPlan;
import com.example.portfolioapi.entity.ProjectStatus;
import com.example.portfolioapi.entity.Role;
import com.example.portfolioapi.entity.Task;
import com.example.portfolioapi.entity.TaskProgress;
import com.example.portfolioapi.entity.User;
import com.example.portfolioapi.repository.ActualCostRepository;
import com.example.portfolioapi.repository.EarnedValueCalculationRepository;
import com.example.portfolioapi.repository.ProjectPlanRepository;
import com.example.portfolioapi.repository.TaskProgressRepository;
import com.example.portfolioapi.repository.TaskRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EarnedValueServiceTest {

    private static final LocalDate REPORT_DATE = LocalDate.of(2026, 1, 5);

    @Mock private ProjectAccessService accessService;
    @Mock private ProjectPlanRepository planRepository;
    @Mock private TaskRepository taskRepository;
    @Mock private TaskProgressRepository progressRepository;
    @Mock private ActualCostRepository costRepository;
    @Mock private EarnedValueCalculationRepository calculationRepository;

    private EarnedValueService service;

    @BeforeEach
    void setUp() {
        service = new EarnedValueService(
                accessService, planRepository, taskRepository, progressRepository,
                costRepository, calculationRepository
        );
    }

    @Test
    void calculatesEvmAndPersistsPlanSnapshot() {
        Project project = project();
        ProjectPlan plan = plan(project, "400.00", "2026-01-01", "2026-01-10");
        Task first = task(plan, 101L, "100.00", "2026-01-01", "2026-01-10");
        Task second = task(plan, 102L, "300.00", "2026-01-01", "2026-01-05");

        prepareCalculation(project, plan, List.of(first, second));
        when(progressRepository.findLatestByProjectIdAndReportDate(5L, REPORT_DATE)).thenReturn(List.of(
                new TaskProgress(first, REPORT_DATE, new BigDecimal("50.00")),
                new TaskProgress(second, REPORT_DATE, new BigDecimal("100.00"))
        ));
        when(costRepository.sumCostsByProjectAndDate(5L, REPORT_DATE)).thenReturn(new BigDecimal("200.00"));
        when(calculationRepository.findByProjectIdAndReportDate(5L, REPORT_DATE)).thenReturn(Optional.empty());
        when(calculationRepository.save(any(EarnedValueCalculation.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        EarnedValueResponse response = service.calculate(5L, REPORT_DATE, "project-manager");

        assertEquals(new BigDecimal("400.00"), response.bac());
        assertEquals(LocalDate.of(2026, 1, 1), response.plannedStartDate());
        assertEquals(LocalDate.of(2026, 1, 10), response.plannedEndDate());
        assertEquals(new BigDecimal("350.00"), response.pv());
        assertEquals(new BigDecimal("350.00"), response.ev());
        assertEquals(new BigDecimal("200.00"), response.ac());
        assertEquals(new BigDecimal("150.00"), response.cv());
        assertEquals(new BigDecimal("0.00"), response.sv());
        assertEquals(new BigDecimal("1.7500"), response.cpi());
        assertEquals(new BigDecimal("1.0000"), response.spi());
        assertEquals(CostDeviationStatus.UNDER_BUDGET, response.assessment().costDeviation());
        assertEquals(ScheduleDeviationStatus.ON_SCHEDULE, response.assessment().scheduleDeviation());
        assertEquals(IndexAssessment.ABOVE_PLAN, response.assessment().cpiAssessment());
        assertEquals(IndexAssessment.ON_PLAN, response.assessment().spiAssessment());
        assertFalse(response.assessment().problematic());
        assertTrue(response.warnings().isEmpty());
    }

    @Test
    void missingProgressIsZeroAndProducesWarningWithAffectedTaskIds() {
        Project project = project();
        ProjectPlan plan = plan(project, "400.00", "2026-01-01", "2026-01-10");
        Task recorded = task(plan, 101L, "100.00", "2026-01-01", "2026-01-10");
        Task missing = task(plan, 102L, "300.00", "2026-01-01", "2026-01-10");

        prepareCalculation(project, plan, List.of(recorded, missing));
        when(progressRepository.findLatestByProjectIdAndReportDate(5L, REPORT_DATE)).thenReturn(List.of(
                new TaskProgress(recorded, REPORT_DATE, new BigDecimal("25.00"))
        ));
        when(costRepository.sumCostsByProjectAndDate(5L, REPORT_DATE)).thenReturn(BigDecimal.ZERO);
        when(calculationRepository.findByProjectIdAndReportDate(5L, REPORT_DATE)).thenReturn(Optional.empty());
        when(calculationRepository.save(any(EarnedValueCalculation.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        EarnedValueResponse response = service.calculate(5L, REPORT_DATE, "project-manager");

        assertEquals(new BigDecimal("25.00"), response.ev());
        assertNull(response.cpi());
        assertEquals(IndexAssessment.UNAVAILABLE, response.assessment().cpiAssessment());
        assertTrue(response.assessment().problematic());
        assertTrue(response.warnings().stream().anyMatch(w ->
                w.code() == CalculationWarningCode.MISSING_PROGRESS_DATA
                        && w.affectedTaskIds().equals(List.of(102L))));
        assertTrue(response.warnings().stream().anyMatch(w ->
                w.code() == CalculationWarningCode.CPI_UNDEFINED_ZERO_AC));
    }

    @Test
    void zeroPvAndAcReturnNullIndicesAndWarningsInsteadOfFailing() {
        LocalDate reportDate = LocalDate.of(2026, 1, 2);
        Project project = project();
        ProjectPlan plan = plan(project, "400.00", "2026-01-05", "2026-01-10");
        Task task = task(plan, 101L, "400.00", "2026-01-05", "2026-01-10");

        prepareCalculation(project, plan, List.of(task));
        when(progressRepository.findLatestByProjectIdAndReportDate(5L, reportDate)).thenReturn(List.of());
        when(costRepository.sumCostsByProjectAndDate(5L, reportDate)).thenReturn(BigDecimal.ZERO);
        when(calculationRepository.findByProjectIdAndReportDate(5L, reportDate)).thenReturn(Optional.empty());
        when(calculationRepository.save(any(EarnedValueCalculation.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        EarnedValueResponse response = service.calculate(5L, reportDate, "project-manager");

        assertEquals(new BigDecimal("0.00"), response.pv());
        assertEquals(new BigDecimal("0.00"), response.ev());
        assertNull(response.cpi());
        assertNull(response.spi());
        assertTrue(response.warnings().stream().anyMatch(w -> w.code() == CalculationWarningCode.MISSING_PROGRESS_DATA));
        assertTrue(response.warnings().stream().anyMatch(w -> w.code() == CalculationWarningCode.CPI_UNDEFINED_ZERO_AC));
        assertTrue(response.warnings().stream().anyMatch(w -> w.code() == CalculationWarningCode.SPI_UNDEFINED_ZERO_PV));
    }

    @Test
    void recalculatingSameDateUpdatesExistingCalculation() {
        Project project = project();
        ProjectPlan plan = plan(project, "100.00", "2026-01-01", "2026-01-10");
        Task task = task(plan, 101L, "100.00", "2026-01-01", "2026-01-10");
        EarnedValueCalculation existing = new EarnedValueCalculation(project, REPORT_DATE);
        ReflectionTestUtils.setField(existing, "id", 777L);

        prepareCalculation(project, plan, List.of(task));
        when(progressRepository.findLatestByProjectIdAndReportDate(5L, REPORT_DATE)).thenReturn(List.of(
                new TaskProgress(task, REPORT_DATE, new BigDecimal("50.00"))
        ));
        when(costRepository.sumCostsByProjectAndDate(5L, REPORT_DATE)).thenReturn(new BigDecimal("20.00"));
        when(calculationRepository.findByProjectIdAndReportDate(5L, REPORT_DATE)).thenReturn(Optional.of(existing));
        when(calculationRepository.save(any(EarnedValueCalculation.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        EarnedValueResponse response = service.calculate(5L, REPORT_DATE, "project-manager");

        assertEquals(777L, response.id());
        assertEquals(new BigDecimal("50.00"), response.ev());
        verify(calculationRepository).save(existing);
    }

    @Test
    void indexOutsideDatabasePrecisionIsReturnedAsNullWithWarning() {
        Project project = project();
        String maximumBudget = "9999999999999.99";
        ProjectPlan plan = plan(project, maximumBudget, "2026-01-01", "2026-01-01");
        Task task = task(plan, 101L, maximumBudget, "2026-01-01", "2026-01-01");

        prepareCalculation(project, plan, List.of(task));
        when(progressRepository.findLatestByProjectIdAndReportDate(5L, REPORT_DATE)).thenReturn(List.of(
                new TaskProgress(task, REPORT_DATE, new BigDecimal("100.00"))
        ));
        when(costRepository.sumCostsByProjectAndDate(5L, REPORT_DATE)).thenReturn(new BigDecimal("0.01"));
        when(calculationRepository.findByProjectIdAndReportDate(5L, REPORT_DATE)).thenReturn(Optional.empty());
        when(calculationRepository.save(any(EarnedValueCalculation.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        EarnedValueResponse response = service.calculate(5L, REPORT_DATE, "project-manager");

        assertNull(response.cpi());
        assertTrue(response.warnings().stream().anyMatch(w -> w.code() == CalculationWarningCode.INDEX_OUT_OF_RANGE));
    }

    @Test
    void projectWithoutTasksCannotBeCalculated() {
        Project project = project();
        ProjectPlan plan = plan(project, "0.00", "2026-01-01", "2026-01-10");
        prepareCalculation(project, plan, List.of());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.calculate(5L, REPORT_DATE, "project-manager")
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
    }

    @Test
    void historyUsesStoredSnapshotAndMarksLegacyRowsInsteadOfUsingCurrentPlan() {
        Project project = project();
        EarnedValueCalculation snapshot = new EarnedValueCalculation(project, REPORT_DATE);
        snapshot.setCalculationValues(
                new BigDecimal("250.00"),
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
        ReflectionTestUtils.setField(snapshot, "id", 99L);

        EarnedValueCalculation legacy = new EarnedValueCalculation(project, LocalDate.of(2025, 12, 31));
        legacy.setCalculationValues(
                null, null, null,
                new BigDecimal("0.00"), new BigDecimal("0.00"), new BigDecimal("0.00"),
                new BigDecimal("0.00"), new BigDecimal("0.00"), null, null, List.of()
        );
        ReflectionTestUtils.setField(legacy, "id", 98L);

        when(accessService.requireViewAccess(5L, "project-manager")).thenReturn(project);
        when(calculationRepository.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(snapshot, legacy), PageRequest.of(0, 20), 2));

        PageResponse<EarnedValueResponse> response = service.getHistory(
                5L, "project-manager", null, null, 0, 20, null
        );

        assertEquals(2, response.content().size());
        assertEquals(new BigDecimal("250.00"), response.content().get(0).bac());
        assertEquals(LocalDate.of(2026, 1, 1), response.content().get(0).plannedStartDate());
        assertTrue(response.content().get(1).warnings().stream().anyMatch(w ->
                w.code() == CalculationWarningCode.LEGACY_SNAPSHOT_INCOMPLETE));
        assertNull(response.content().get(1).bac());
    }

    private void prepareCalculation(Project project, ProjectPlan plan, List<Task> tasks) {
        when(accessService.requireCalculationAccess(5L, "project-manager")).thenReturn(project);
        when(planRepository.findByProjectId(5L)).thenReturn(Optional.of(plan));
        when(taskRepository.findByPlanId(plan.getId())).thenReturn(tasks);
    }

    private Project project() {
        User portfolioManager = new User(
                new Role("PORTFOLIO_MANAGER", "Portfolio manager"),
                "portfolio-manager", "password-hash", "Portfolio Manager", "portfolio@example.com"
        );
        User projectManager = new User(
                new Role("PROJECT_MANAGER", "Project manager"),
                "project-manager", "password-hash", "Project Manager", "project@example.com"
        );
        Project project = new Project(
                new Portfolio(portfolioManager, "Portfolio", null),
                projectManager,
                "Project",
                null,
                LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 12, 31)
        );
        ReflectionTestUtils.setField(project, "id", 5L);
        project.setStatus(ProjectStatus.IN_PROGRESS);
        return project;
    }

    private ProjectPlan plan(Project project, String budget, String start, String end) {
        ProjectPlan plan = new ProjectPlan(project, LocalDate.parse(start), LocalDate.parse(end));
        plan.setBudget(new BigDecimal(budget));
        ReflectionTestUtils.setField(plan, "id", 7L);
        return plan;
    }

    private Task task(ProjectPlan plan, Long id, String cost, String start, String end) {
        Task task = new Task(
                plan,
                "Task " + id,
                null,
                LocalDate.parse(start),
                LocalDate.parse(end),
                new BigDecimal(cost)
        );
        ReflectionTestUtils.setField(task, "id", id);
        return task;
    }
}
