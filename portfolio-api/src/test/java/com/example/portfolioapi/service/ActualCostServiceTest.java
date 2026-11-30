package com.example.portfolioapi.service;

import com.example.portfolioapi.dto.cost.UpdateActualCostRequest;
import com.example.portfolioapi.entity.ActualCost;
import com.example.portfolioapi.entity.Portfolio;
import com.example.portfolioapi.entity.Project;
import com.example.portfolioapi.entity.ProjectPlan;
import com.example.portfolioapi.entity.Role;
import com.example.portfolioapi.entity.Task;
import com.example.portfolioapi.entity.User;
import com.example.portfolioapi.repository.ActualCostRepository;
import com.example.portfolioapi.repository.TaskRepository;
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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ActualCostServiceTest {
    @Mock private ActualCostRepository costRepository;
    @Mock private TaskRepository taskRepository;
    @Mock private ProjectAccessService accessService;
    private ActualCostService service;

    @BeforeEach
    void init() {
        service = new ActualCostService(costRepository, taskRepository, accessService);
    }

    @Test
    void updateCostChangesSameRecordWithoutCreatingAnother() {
        Task task = task(7L);
        ActualCost cost = new ActualCost(task, LocalDate.of(2026, 2, 1),
                new BigDecimal("100.00"), "first");
        ReflectionTestUtils.setField(cost, "id", 31L);
        when(taskRepository.findById(7L)).thenReturn(Optional.of(task));
        when(costRepository.findById(31L)).thenReturn(Optional.of(cost));
        when(costRepository.save(cost)).thenReturn(cost);

        var response = service.updateCost(7L, 31L,
                new UpdateActualCostRequest(LocalDate.of(2026, 2, 3),
                        new BigDecimal("250.00"), "corrected"), "project-manager");

        assertEquals(31L, response.id());
        assertEquals(LocalDate.of(2026, 2, 3), cost.getCostDate());
        assertEquals(new BigDecimal("250.00"), response.amount());
        assertEquals("corrected", response.description());
        verify(accessService).requireManageAccess(5L, "project-manager");
        verify(costRepository).save(cost);
    }

    @Test
    void rejectsCostBelongingToAnotherTask() {
        Task requestedTask = task(7L);
        Task otherTask = task(8L);
        ActualCost cost = new ActualCost(otherTask, LocalDate.of(2026, 3, 1),
                new BigDecimal("100.00"), null);
        when(taskRepository.findById(7L)).thenReturn(Optional.of(requestedTask));
        when(costRepository.findById(31L)).thenReturn(Optional.of(cost));

        var exception = assertThrows(ResponseStatusException.class, () ->
                service.updateCost(7L, 31L,
                        new UpdateActualCostRequest(LocalDate.of(2026, 3, 2),
                                new BigDecimal("300.00"), null), "project-manager"));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        verify(costRepository, never()).save(any());
    }

    @Test
    void rejectsFutureDateWithoutChangingExistingCost() {
        Task task = task(7L);
        ActualCost cost = new ActualCost(task, LocalDate.of(2026, 3, 1),
                new BigDecimal("100.00"), "old");
        when(taskRepository.findById(7L)).thenReturn(Optional.of(task));
        when(costRepository.findById(31L)).thenReturn(Optional.of(cost));

        var exception = assertThrows(ResponseStatusException.class, () ->
                service.updateCost(7L, 31L,
                        new UpdateActualCostRequest(LocalDate.now().plusDays(1),
                                new BigDecimal("300.00"), "new"), "project-manager"));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        assertEquals(new BigDecimal("100.00"), cost.getAmount());
        verify(costRepository, never()).save(any());
    }

    @Test
    void cancelledProjectCannotBeModified() {
        Task task = task(7L);
        when(taskRepository.findById(7L)).thenReturn(Optional.of(task));
        when(accessService.requireManageAccess(5L, "project-manager"))
                .thenThrow(new ResponseStatusException(HttpStatus.CONFLICT, "Проект отменён"));

        var exception = assertThrows(ResponseStatusException.class, () ->
                service.updateCost(7L, 31L,
                        new UpdateActualCostRequest(LocalDate.of(2026, 3, 1),
                                new BigDecimal("300.00"), null), "project-manager"));

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        verify(costRepository, never()).findById(31L);
    }

    @Test
    void returnsFilteredPagedHistoryWithStableSorting() {
        Task task = task(7L);
        ActualCost cost = new ActualCost(task, LocalDate.of(2026, 3, 3),
                new BigDecimal("35.00"), null);
        ReflectionTestUtils.setField(cost, "id", 31L);
        when(taskRepository.findById(7L)).thenReturn(Optional.of(task));
        when(costRepository.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(cost)));

        var response = service.getCostHistory(7L, "portfolio-manager",
                LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 31),
                0, 20, List.of("costDate,desc"));

        assertEquals(1, response.content().size());
        assertEquals(31L, response.content().getFirst().id());
        verify(accessService).requireViewAccess(5L, "portfolio-manager");
        verify(costRepository).findAll(any(Specification.class), any(Pageable.class));
    }

    @Test
    void refusesIncompleteDateRangeAndUnknownSort() {
        Task task = task(7L);
        when(taskRepository.findById(7L)).thenReturn(Optional.of(task));

        var incomplete = assertThrows(ResponseStatusException.class, () ->
                service.getCostHistory(7L, "project-manager",
                        LocalDate.of(2026, 3, 1), null, 0, 20, null));
        var unknownSort = assertThrows(ResponseStatusException.class, () ->
                service.getCostHistory(7L, "project-manager",
                        null, null, 0, 20, List.of("task.secret,asc")));

        assertEquals(HttpStatus.BAD_REQUEST, incomplete.getStatusCode());
        assertEquals(HttpStatus.BAD_REQUEST, unknownSort.getStatusCode());
        verify(costRepository, never()).findAll(any(Specification.class), any(Pageable.class));
    }

    private Task task(Long id) {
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
        ReflectionTestUtils.setField(task, "id", id);
        return task;
    }
}
