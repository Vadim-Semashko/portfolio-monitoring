package com.example.portfolioapi.service;

import com.example.portfolioapi.dto.common.PageResponse;
import com.example.portfolioapi.dto.task.CreateTaskRequest;
import com.example.portfolioapi.dto.task.TaskResponse;
import com.example.portfolioapi.dto.task.UpdateTaskRequest;
import com.example.portfolioapi.entity.ProjectPlan;
import com.example.portfolioapi.entity.Task;
import com.example.portfolioapi.repository.ProjectPlanRepository;
import com.example.portfolioapi.repository.TaskRepository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class TaskService {

    private final TaskRepository taskRepository;
    private final ProjectPlanRepository planRepository;
    private final ProjectAccessService accessService;
    private final ProjectStatusService projectStatusService;

    public TaskService(
            TaskRepository taskRepository,
            ProjectPlanRepository planRepository,
            ProjectAccessService accessService,
            ProjectStatusService projectStatusService
    ) {
        this.taskRepository = taskRepository;
        this.planRepository = planRepository;
        this.accessService = accessService;
        this.projectStatusService = projectStatusService;
    }

    @Transactional
    public TaskResponse createTask(Long planId, CreateTaskRequest request, String username) {
        ProjectPlan planReference = planRepository.findById(planId)
                .orElseThrow(this::planNotFound);

        accessService.requireManageAccess(planReference.getProject().getId(), username);

        ProjectPlan plan = planRepository.findByIdForUpdate(planId)
                .orElseThrow(this::planNotFound);

        validateTaskDates(
                request.plannedStartDate(),
                request.plannedEndDate(),
                plan
        );

        Task task = new Task(
                plan,
                request.name(),
                request.description(),
                request.plannedStartDate(),
                request.plannedEndDate(),
                request.plannedCost()
        );

        Task savedTask = taskRepository.saveAndFlush(task);
        recalculateBudget(plan);
        projectStatusService.recalculateStatus(plan.getProject().getId());

        return toResponse(savedTask);
    }

    @Transactional(readOnly = true)
    public PageResponse<TaskResponse> getTasks(
            Long planId, String username, String search, int page, int size, List<String> sort
    ) {
        ProjectPlan plan = planRepository.findById(planId)
                .orElseThrow(this::planNotFound);

        accessService.requireViewAccess(plan.getProject().getId(), username);

        Pageable pageable = HistoryPageSupport.pageable(
                page,
                size,
                sort,
                "plannedStartDate",
                Set.of("id", "name", "plannedStartDate", "plannedEndDate", "plannedCost"),
                Sort.Direction.ASC
        );
        String normalizedSearch = search == null ? "" : search.trim().toLowerCase(Locale.ROOT);
        Page<TaskResponse> result = taskRepository
                .findByPlanIdAndNameContainingIgnoreCase(planId, normalizedSearch, pageable)
                .map(this::toResponse);

        return PageResponse.from(result);
    }

    @Transactional
    public TaskResponse updateTask(Long taskId, UpdateTaskRequest request, String username) {
        Task taskReference = taskRepository.findById(taskId)
                .orElseThrow(this::taskNotFound);

        Long projectId = taskReference.getPlan().getProject().getId();
        Long planId = taskReference.getPlan().getId();

        accessService.requireManageAccess(projectId, username);

        ProjectPlan plan = planRepository.findByIdForUpdate(planId)
                .orElseThrow(this::planNotFound);

        Task task = taskRepository.findByIdForUpdate(taskId)
                .orElseThrow(this::taskNotFound);

        validateTaskDates(request.plannedStartDate(), request.plannedEndDate(), plan);

        task.setName(request.name());
        task.setDescription(request.description());
        task.setPlannedStartDate(request.plannedStartDate());
        task.setPlannedEndDate(request.plannedEndDate());
        task.setPlannedCost(request.plannedCost());

        Task savedTask = taskRepository.saveAndFlush(task);
        recalculateBudget(plan);

        return toResponse(savedTask);
    }

    private void validateTaskDates(
            java.time.LocalDate plannedStartDate,
            java.time.LocalDate plannedEndDate,
            ProjectPlan plan
    ) {
        if (plannedEndDate.isBefore(plannedStartDate)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Некорректные сроки работы");
        }

        if (plannedStartDate.isBefore(plan.getPlannedStartDate())
                || plannedEndDate.isAfter(plan.getPlannedEndDate())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Сроки работы выходят за границы плана");
        }
    }

    private void recalculateBudget(ProjectPlan plan) {
        BigDecimal totalCost = taskRepository.sumPlannedCostByPlanId(plan.getId());
        plan.setBudget(totalCost != null ? totalCost : BigDecimal.ZERO);
    }

    private ResponseStatusException planNotFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "План проекта не найден");
    }

    private ResponseStatusException taskNotFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Работа не найдена");
    }

    private TaskResponse toResponse(Task task) {
        return new TaskResponse(
                task.getId(),
                task.getPlan().getId(),
                task.getName(),
                task.getDescription(),
                task.getPlannedStartDate(),
                task.getPlannedEndDate(),
                task.getPlannedCost()
        );
    }
}
