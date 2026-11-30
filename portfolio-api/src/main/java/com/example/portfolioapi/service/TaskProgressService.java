package com.example.portfolioapi.service;

import com.example.portfolioapi.dto.common.PageResponse;
import com.example.portfolioapi.dto.progress.SaveTaskProgressRequest;
import com.example.portfolioapi.dto.progress.TaskProgressResponse;
import com.example.portfolioapi.entity.Task;
import com.example.portfolioapi.entity.TaskProgress;
import com.example.portfolioapi.repository.TaskProgressRepository;
import com.example.portfolioapi.repository.TaskRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@Service
public class TaskProgressService {
    private final TaskProgressRepository progressRepository;
    private final TaskRepository taskRepository;
    private final ProjectAccessService accessService;
    private final ProjectStatusService projectStatusService;

    public TaskProgressService(
            TaskProgressRepository progressRepository,
            TaskRepository taskRepository,
            ProjectAccessService accessService,
            ProjectStatusService projectStatusService
    ) {
        this.progressRepository = progressRepository;
        this.taskRepository = taskRepository;
        this.accessService = accessService;
        this.projectStatusService = projectStatusService;
    }

    @Transactional
    public TaskProgressResponse saveProgress(Long taskId, SaveTaskProgressRequest request, String username) {
        Task task = getTask(taskId);
        Long projectId = task.getPlan().getProject().getId();
        accessService.requireManageAccess(projectId, username);
        validateDate(request.reportDate(), task.getPlan().getProject().getStartDate());

        TaskProgress progress = progressRepository.findByTaskIdAndReportDate(taskId, request.reportDate())
                .orElseGet(() -> new TaskProgress(task, request.reportDate(), request.completionPercent()));
        progress.setCompletionPercent(request.completionPercent());
        TaskProgress saved = progressRepository.saveAndFlush(progress);
        projectStatusService.recalculateStatus(projectId);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public PageResponse<TaskProgressResponse> getProgressHistory(
            Long taskId, String username, LocalDate fromDate, LocalDate toDate,
            int page, int size, List<String> sort
    ) {
        Task task = getTask(taskId);
        accessService.requireViewAccess(task.getPlan().getProject().getId(), username);
        HistoryPageSupport.validateDates(fromDate, toDate);
        Pageable pageable = HistoryPageSupport.pageable(
                page, size, sort, "reportDate", Set.of("reportDate", "completionPercent", "id")
        );
        Specification<TaskProgress> specification = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("task").get("id"), taskId));
            if (fromDate != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.<LocalDate>get("reportDate"), fromDate));
                predicates.add(cb.lessThanOrEqualTo(root.<LocalDate>get("reportDate"), toDate));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        Page<TaskProgressResponse> result = progressRepository.findAll(specification, pageable).map(this::toResponse);
        return PageResponse.from(result);
    }

    private Task getTask(Long taskId) {
        return taskRepository.findById(taskId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Работа не найдена"));
    }

    private void validateDate(LocalDate reportDate, LocalDate projectStartDate) {
        if (reportDate.isBefore(projectStartDate)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Отчётная дата раньше начала проекта");
        }
        if (reportDate.isAfter(LocalDate.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Нельзя регистрировать выполнение на будущую дату");
        }
    }

    private TaskProgressResponse toResponse(TaskProgress progress) {
        return new TaskProgressResponse(
                progress.getId(), progress.getTask().getId(),
                progress.getReportDate(), progress.getCompletionPercent()
        );
    }
}
