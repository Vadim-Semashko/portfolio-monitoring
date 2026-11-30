package com.example.portfolioapi.service;

import com.example.portfolioapi.dto.progress.SaveTaskProgressRequest;
import com.example.portfolioapi.entity.Portfolio;
import com.example.portfolioapi.entity.Project;
import com.example.portfolioapi.entity.ProjectPlan;
import com.example.portfolioapi.entity.Role;
import com.example.portfolioapi.entity.Task;
import com.example.portfolioapi.entity.TaskProgress;
import com.example.portfolioapi.entity.User;
import com.example.portfolioapi.repository.TaskProgressRepository;
import com.example.portfolioapi.repository.TaskRepository;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.Mockito;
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

import static org.mockito.ArgumentMatchers.any;

@ExtendWith(MockitoExtension.class)
class TaskProgressServiceHistoryTest {
    @Mock private TaskProgressRepository progressRepository;
    @Mock private TaskRepository taskRepository;
    @Mock private ProjectAccessService accessService;
    @Mock private ProjectStatusService statusService;
    private TaskProgressService service;

    @BeforeEach
    void init() {
        service = new TaskProgressService(progressRepository, taskRepository, accessService, statusService);
    }

    @Test
    void updateExistingProgressKeepsRecordAndRecalculatesProjectStatus() {
        Task task = task();
        TaskProgress progress = new TaskProgress(task, LocalDate.of(2026, 2, 1), new BigDecimal("25.00"));
        ReflectionTestUtils.setField(progress, "id", 10L);
        Mockito.when(taskRepository.findById(7L)).thenReturn(Optional.of(task));
        Mockito.when(progressRepository.findByTaskIdAndReportDate(7L, LocalDate.of(2026, 2, 1)))
                .thenReturn(Optional.of(progress));
        Mockito.when(progressRepository.saveAndFlush(progress)).thenReturn(progress);

        var response = service.saveProgress(7L, new SaveTaskProgressRequest(
                LocalDate.of(2026, 2, 1), new BigDecimal("60.00")), "project-manager");

        Assertions.assertEquals(10L, response.id());
        Assertions.assertEquals(new BigDecimal("60.00"), response.completionPercent());
        Mockito.verify(accessService).requireManageAccess(5L, "project-manager");
        Mockito.verify(statusService).recalculateStatus(5L);
    }

    @Test
    void paginatedHistoryAllowsPortfolioManagerToRead() {
        Task task = task();
        TaskProgress progress = new TaskProgress(task, LocalDate.of(2026, 2, 1), new BigDecimal("30.00"));
        ReflectionTestUtils.setField(progress, "id", 10L);
        Mockito.when(taskRepository.findById(7L)).thenReturn(Optional.of(task));
        Mockito.when(progressRepository.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(progress)));

        var response = service.getProgressHistory(7L, "portfolio-manager",
                LocalDate.of(2026, 2, 1), LocalDate.of(2026, 2, 28),
                0, 20, List.of("reportDate,asc"));

        Assertions.assertEquals(1, response.totalElements());
        Assertions.assertEquals(10L, response.content().getFirst().id());
        Mockito.verify(accessService).requireViewAccess(5L, "portfolio-manager");
    }

    @Test
    void invertedDatePeriodReturnsBadRequest() {
        Mockito.when(taskRepository.findById(7L)).thenReturn(Optional.of(task()));

        ResponseStatusException exception = Assertions.assertThrows(ResponseStatusException.class, () ->
                service.getProgressHistory(7L, "project-manager",
                        LocalDate.of(2026, 3, 1), LocalDate.of(2026, 2, 1),
                        0, 20, null));

        Assertions.assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        Mockito.verify(progressRepository, Mockito.never()).findAll(any(Specification.class), any(Pageable.class));
    }

    private Task task() {
        var portfolioManager = new User(new Role("PORTFOLIO_MANAGER", "portfolio manager"),
                "portfolio", "hash", "Portfolio Manager", "p@example.com");
        var projectManager = new User(new Role("PROJECT_MANAGER", "project manager"),
                "project", "hash", "Project Manager", "m@example.com");
        Project project = new Project(new Portfolio(portfolioManager, "Portfolio", null),
                projectManager, "Project", null, LocalDate.of(2026, 1, 1), LocalDate.of(2027, 12, 31));
        ReflectionTestUtils.setField(project, "id", 5L);
        ProjectPlan plan = new ProjectPlan(project, LocalDate.of(2026, 1, 1), LocalDate.of(2027, 12, 31));
        Task task = new Task(plan, "Task", null,
                LocalDate.of(2026, 1, 1), LocalDate.of(2027, 12, 31), new BigDecimal("500.00"));
        ReflectionTestUtils.setField(task, "id", 7L);
        return task;
    }
}
