package com.example.portfolioapi.service;

import com.example.portfolioapi.dto.plan.UpdateProjectPlanRequest;
import com.example.portfolioapi.entity.Portfolio;
import com.example.portfolioapi.entity.Project;
import com.example.portfolioapi.entity.ProjectPlan;
import com.example.portfolioapi.entity.Role;
import com.example.portfolioapi.entity.Task;
import com.example.portfolioapi.entity.User;
import com.example.portfolioapi.repository.ProjectPlanRepository;
import com.example.portfolioapi.repository.TaskRepository;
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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProjectPlanServiceTest {

    @Mock
    private ProjectPlanRepository planRepository;
    @Mock
    private TaskRepository taskRepository;
    @Mock
    private ProjectAccessService accessService;

    private ProjectPlanService planService;

    @BeforeEach
    void setUp() {
        planService = new ProjectPlanService(planRepository, taskRepository, accessService);
    }

    @Test
    void updatePlanChangesDatesAndKeepsBudgetDerivedFromTasks() {
        Project project = project();
        ProjectPlan plan = plan(project);
        Task task = task(plan, LocalDate.of(2026, 2, 1), LocalDate.of(2026, 5, 1));

        when(accessService.requireManageAccess(5L, "project-manager")).thenReturn(project);
        when(planRepository.findByProjectIdForUpdate(5L)).thenReturn(Optional.of(plan));
        when(taskRepository.findByPlanId(9L)).thenReturn(List.of(task));
        when(taskRepository.sumPlannedCostByPlanId(9L)).thenReturn(new BigDecimal("1250.00"));

        var response = planService.updatePlan(
                5L,
                new UpdateProjectPlanRequest(
                        LocalDate.of(2026, 1, 15),
                        LocalDate.of(2026, 10, 15)
                ),
                "project-manager"
        );

        assertEquals(LocalDate.of(2026, 1, 15), response.plannedStartDate());
        assertEquals(LocalDate.of(2026, 10, 15), response.plannedEndDate());
        assertEquals(new BigDecimal("1250.00"), response.budget());
    }

    @Test
    void updatePlanRejectsDatesOutsideProject() {
        Project project = project();
        ProjectPlan plan = plan(project);

        when(accessService.requireManageAccess(5L, "project-manager")).thenReturn(project);
        when(planRepository.findByProjectIdForUpdate(5L)).thenReturn(Optional.of(plan));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> planService.updatePlan(
                        5L,
                        new UpdateProjectPlanRequest(
                                LocalDate.of(2025, 12, 31),
                                LocalDate.of(2026, 10, 15)
                        ),
                        "project-manager"
                )
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
    }

    @Test
    void updatePlanRejectsNewPeriodThatExcludesExistingTask() {
        Project project = project();
        ProjectPlan plan = plan(project);
        Task task = task(plan, LocalDate.of(2026, 2, 1), LocalDate.of(2026, 11, 1));

        when(accessService.requireManageAccess(5L, "project-manager")).thenReturn(project);
        when(planRepository.findByProjectIdForUpdate(5L)).thenReturn(Optional.of(plan));
        when(taskRepository.findByPlanId(9L)).thenReturn(List.of(task));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> planService.updatePlan(
                        5L,
                        new UpdateProjectPlanRequest(
                                LocalDate.of(2026, 1, 15),
                                LocalDate.of(2026, 10, 15)
                        ),
                        "project-manager"
                )
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
    }

    @Test
    void updatePlanReturnsNotFoundWhenPlanDoesNotExist() {
        when(accessService.requireManageAccess(5L, "project-manager")).thenReturn(project());
        when(planRepository.findByProjectIdForUpdate(5L)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> planService.updatePlan(
                        5L,
                        new UpdateProjectPlanRequest(
                                LocalDate.of(2026, 1, 15),
                                LocalDate.of(2026, 10, 15)
                        ),
                        "project-manager"
                )
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        verify(planRepository).findByProjectIdForUpdate(5L);
    }

    private Project project() {
        User manager = new User(
                new Role("PROJECT_MANAGER", "Project manager"),
                "project-manager",
                "password-hash",
                "Project Manager",
                "project@example.com"
        );
        User portfolioManager = new User(
                new Role("PORTFOLIO_MANAGER", "Portfolio manager"),
                "portfolio-manager",
                "password-hash",
                "Portfolio Manager",
                "portfolio@example.com"
        );
        Portfolio portfolio = new Portfolio(portfolioManager, "Portfolio", null);
        Project project = new Project(
                portfolio,
                manager,
                "Project",
                null,
                LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 12, 31)
        );
        ReflectionTestUtils.setField(project, "id", 5L);
        return project;
    }

    private ProjectPlan plan(Project project) {
        ProjectPlan plan = new ProjectPlan(
                project,
                LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 12, 31)
        );
        ReflectionTestUtils.setField(plan, "id", 9L);
        return plan;
    }

    private Task task(ProjectPlan plan, LocalDate start, LocalDate end) {
        return new Task(plan, "Task", null, start, end, new BigDecimal("1250.00"));
    }
}
