package com.example.portfolioapi.service;

import com.example.portfolioapi.dto.common.PageResponse;
import com.example.portfolioapi.dto.task.TaskResponse;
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
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TaskServiceListTest {

    @Mock
    private TaskRepository taskRepository;
    @Mock
    private ProjectPlanRepository planRepository;
    @Mock
    private ProjectAccessService accessService;
    @Mock
    private ProjectStatusService projectStatusService;

    private TaskService service;
    private ProjectPlan plan;

    @BeforeEach
    void setUp() {
        service = new TaskService(taskRepository, planRepository, accessService, projectStatusService);
        User pm = new User(new Role("PORTFOLIO_MANAGER", "Portfolio manager"),
                "portfolio-manager", "hash", "Portfolio manager", "portfolio@example.com");
        User projectManager = new User(new Role("PROJECT_MANAGER", "Project manager"),
                "project-manager", "hash", "Project manager", "project@example.com");
        Project project = new Project(new Portfolio(pm, "Portfolio", null), projectManager,
                "Project", null, LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31));
        ReflectionTestUtils.setField(project, "id", 5L);
        plan = new ProjectPlan(project, LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31));
        ReflectionTestUtils.setField(plan, "id", 9L);
    }

    @Test
    void getTasksReturnsContractPageResponse() {
        Task task = new Task(plan, "Development", null, LocalDate.of(2026, 3, 1),
                LocalDate.of(2026, 6, 30), new BigDecimal("1200.00"));
        ReflectionTestUtils.setField(task, "id", 7L);
        when(planRepository.findById(9L)).thenReturn(Optional.of(plan));
        when(accessService.requireViewAccess(5L, "project-manager")).thenReturn(plan.getProject());
        when(taskRepository.findByPlanIdAndNameContainingIgnoreCase(eq(9L), eq("dev"), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(task)));

        PageResponse<TaskResponse> response = service.getTasks(
                9L, "project-manager", " Dev ", 0, 20, List.of("plannedStartDate,asc")
        );
        assertEquals(1L, response.totalElements());
        assertEquals(0, response.page());
        assertEquals(1, response.content().size());
        assertEquals("Development", response.content().get(0).name());
        verify(accessService).requireViewAccess(5L, "project-manager");
    }

    @Test
    void getTasksRejectsExcessivePageSize() {
        when(planRepository.findById(9L)).thenReturn(Optional.of(plan));
        when(accessService.requireViewAccess(5L, "project-manager")).thenReturn(plan.getProject());
        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> service.getTasks(9L, "project-manager", null, 0, 101, null));
        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verify(taskRepository, never()).findByPlanIdAndNameContainingIgnoreCase(
                eq(9L), any(), any(Pageable.class));
    }

    @Test
    void getTasksRejectsUnknownSortField() {
        when(planRepository.findById(9L)).thenReturn(Optional.of(plan));
        when(accessService.requireViewAccess(5L, "project-manager")).thenReturn(plan.getProject());
        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> service.getTasks(9L, "project-manager", null, 0, 20, List.of("portfolioId,desc")));
        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
    }
}
