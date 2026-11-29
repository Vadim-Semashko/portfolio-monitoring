package com.example.portfolioapi.service;

import com.example.portfolioapi.dto.plan.CreateProjectPlanRequest;
import com.example.portfolioapi.dto.plan.ProjectPlanResponse;
import com.example.portfolioapi.dto.plan.UpdateProjectPlanRequest;
import com.example.portfolioapi.entity.Project;
import com.example.portfolioapi.entity.ProjectPlan;
import com.example.portfolioapi.entity.Task;
import com.example.portfolioapi.repository.ProjectPlanRepository;
import com.example.portfolioapi.repository.TaskRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;

@Service
public class ProjectPlanService {

    private final ProjectPlanRepository planRepository;
    private final TaskRepository taskRepository;
    private final ProjectAccessService accessService;

    public ProjectPlanService(
            ProjectPlanRepository planRepository,
            TaskRepository taskRepository,
            ProjectAccessService accessService
    ) {
        this.planRepository = planRepository;
        this.taskRepository = taskRepository;
        this.accessService = accessService;
    }

    @Transactional
    public ProjectPlanResponse createPlan(Long projectId, CreateProjectPlanRequest request, String username) {
        Project project = accessService.requireManageAccess(projectId, username);

        if (planRepository.existsByProjectId(projectId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "План проекта уже существует");
        }

        validatePlanDates(request.plannedStartDate(), request.plannedEndDate(), project);

        ProjectPlan plan = new ProjectPlan(
                project,
                request.plannedStartDate(),
                request.plannedEndDate()
        );

        return toResponse(planRepository.save(plan));
    }

    @Transactional(readOnly = true)
    public ProjectPlanResponse getPlan(Long projectId, String username) {
        accessService.requireViewAccess(projectId, username);

        ProjectPlan plan = planRepository
                .findByProjectId(projectId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "План проекта не найден"));

        return toResponse(plan);
    }

    @Transactional
    public ProjectPlanResponse updatePlan(
            Long projectId,
            UpdateProjectPlanRequest request,
            String username
    ) {
        Project project = accessService.requireManageAccess(projectId, username);

        ProjectPlan plan = planRepository.findByProjectIdForUpdate(projectId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "План проекта не найден"));

        validatePlanDates(request.plannedStartDate(), request.plannedEndDate(), project);

        List<Task> tasks = taskRepository.findByPlanId(plan.getId());
        boolean hasTaskOutsideNewPeriod = tasks.stream().anyMatch(task ->
                task.getPlannedStartDate().isBefore(request.plannedStartDate())
                        || task.getPlannedEndDate().isAfter(request.plannedEndDate())
        );

        if (hasTaskOutsideNewPeriod) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Новые сроки плана выходят за пределы сроков одной или нескольких работ"
            );
        }

        plan.setPlannedStartDate(request.plannedStartDate());
        plan.setPlannedEndDate(request.plannedEndDate());

        BigDecimal budget = taskRepository.sumPlannedCostByPlanId(plan.getId());
        plan.setBudget(budget != null ? budget : BigDecimal.ZERO);

        return toResponse(plan);
    }

    private void validatePlanDates(
            java.time.LocalDate plannedStartDate,
            java.time.LocalDate plannedEndDate,
            Project project
    ) {
        if (plannedEndDate.isBefore(plannedStartDate)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Дата окончания плана раньше даты начала");
        }

        if (plannedStartDate.isBefore(project.getStartDate())
                || plannedEndDate.isAfter(project.getEndDate())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Сроки плана выходят за границы проекта");
        }
    }

    private ProjectPlanResponse toResponse(ProjectPlan plan) {
        return new ProjectPlanResponse(
                plan.getId(),
                plan.getProject().getId(),
                plan.getBudget(),
                plan.getPlannedStartDate(),
                plan.getPlannedEndDate()
        );
    }
}
