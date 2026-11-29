package com.example.portfolioapi.service;

import com.example.portfolioapi.dto.task.CreateTaskRequest;
import com.example.portfolioapi.dto.task.UpdateTaskRequest;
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
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TaskServiceTest {

    @Mock
    private TaskRepository taskRepository;
    @Mock
    private ProjectPlanRepository planRepository;
    @Mock
    private ProjectAccessService accessService;
    @Mock
    private ProjectStatusService projectStatusService;

    private TaskService taskService;

    @BeforeEach
    void setUp() {
        taskService = new TaskService(taskRepository, planRepository, accessService, projectStatusService);
    }

    @Test
    void createTaskAddsTaskRecalculatesBudgetAndProjectStatus() {
        Project project = project();
        ProjectPlan plan = plan(project);
        Task savedTask = new Task(
                plan,
                "New task",
                null,
                LocalDate.of(2026, 3, 1),
                LocalDate.of(2026, 6, 30),
                new BigDecimal("900.00")
        );
        ReflectionTestUtils.setField(savedTask, "id", 8L);

        when(planRepository.findById(9L)).thenReturn(Optional.of(plan));
        when(accessService.requireManageAccess(5L, "project-manager")).thenReturn(project);
        when(planRepository.findByIdForUpdate(9L)).thenReturn(Optional.of(plan));
        when(taskRepository.saveAndFlush(any(Task.class))).thenReturn(savedTask);
        when(taskRepository.sumPlannedCostByPlanId(9L)).thenReturn(new BigDecimal("900.00"));

        var response = taskService.createTask(
                9L,
                new CreateTaskRequest(
                        "New task",
                        null,
                        LocalDate.of(2026, 3, 1),
                        LocalDate.of(2026, 6, 30),
                        new BigDecimal("900.00")
                ),
                "project-manager"
        );

        assertEquals("New task", response.name());
        assertEquals(new BigDecimal("900.00"), plan.getBudget());
        verify(projectStatusService).recalculateStatus(5L);
    }

    @Test
    void updateTaskChangesFieldsAndRecalculatesPlanBudget() {
        Project project = project();
        ProjectPlan plan = plan(project);
        Task task = task(plan);

        when(taskRepository.findById(7L)).thenReturn(Optional.of(task));
        when(accessService.requireManageAccess(5L, "project-manager")).thenReturn(project);
        when(planRepository.findByIdForUpdate(9L)).thenReturn(Optional.of(plan));
        when(taskRepository.findByIdForUpdate(7L)).thenReturn(Optional.of(task));
        when(taskRepository.saveAndFlush(task)).thenReturn(task);
        when(taskRepository.sumPlannedCostByPlanId(9L)).thenReturn(new BigDecimal("1750.00"));

        var response = taskService.updateTask(
                7L,
                new UpdateTaskRequest(
                        "Updated task",
                        "Updated description",
                        LocalDate.of(2026, 3, 1),
                        LocalDate.of(2026, 7, 31),
                        new BigDecimal("1750.00")
                ),
                "project-manager"
        );

        assertEquals("Updated task", response.name());
        assertEquals("Updated description", response.description());
        assertEquals(new BigDecimal("1750.00"), response.plannedCost());
        assertEquals(new BigDecimal("1750.00"), plan.getBudget());
        verify(projectStatusService, never()).recalculateStatus(5L);
    }

    @Test
    void updateTaskRejectsDatesOutsidePlan() {
        Project project = project();
        ProjectPlan plan = plan(project);
        Task task = task(plan);

        when(taskRepository.findById(7L)).thenReturn(Optional.of(task));
        when(accessService.requireManageAccess(5L, "project-manager")).thenReturn(project);
        when(planRepository.findByIdForUpdate(9L)).thenReturn(Optional.of(plan));
        when(taskRepository.findByIdForUpdate(7L)).thenReturn(Optional.of(task));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> taskService.updateTask(
                        7L,
                        new UpdateTaskRequest(
                                "Updated task",
                                null,
                                LocalDate.of(2025, 12, 31),
                                LocalDate.of(2026, 7, 31),
                                new BigDecimal("1750.00")
                        ),
                        "project-manager"
                )
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verify(taskRepository, never()).saveAndFlush(task);
    }

    @Test
    void updateTaskReturnsNotFoundWhenTaskDoesNotExist() {
        when(taskRepository.findById(7L)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> taskService.updateTask(
                        7L,
                        new UpdateTaskRequest(
                                "Updated task",
                                null,
                                LocalDate.of(2026, 3, 1),
                                LocalDate.of(2026, 7, 31),
                                new BigDecimal("1750.00")
                        ),
                        "project-manager"
                )
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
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

    private Task task(ProjectPlan plan) {
        Task task = new Task(
                plan,
                "Original task",
                "Original description",
                LocalDate.of(2026, 2, 1),
                LocalDate.of(2026, 8, 31),
                new BigDecimal("1000.00")
        );
        ReflectionTestUtils.setField(task, "id", 7L);
        return task;
    }
}
