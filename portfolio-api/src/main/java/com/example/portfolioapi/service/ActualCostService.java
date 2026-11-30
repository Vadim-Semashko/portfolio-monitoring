package com.example.portfolioapi.service;

import com.example.portfolioapi.dto.common.PageResponse;
import com.example.portfolioapi.dto.cost.ActualCostResponse;
import com.example.portfolioapi.dto.cost.CreateActualCostRequest;
import com.example.portfolioapi.dto.cost.UpdateActualCostRequest;
import com.example.portfolioapi.entity.ActualCost;
import com.example.portfolioapi.entity.Task;
import com.example.portfolioapi.repository.ActualCostRepository;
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
public class ActualCostService {
    private final ActualCostRepository costRepository;
    private final TaskRepository taskRepository;
    private final ProjectAccessService accessService;

    public ActualCostService(ActualCostRepository costRepository, TaskRepository taskRepository, ProjectAccessService accessService) {
        this.costRepository = costRepository;
        this.taskRepository = taskRepository;
        this.accessService = accessService;
    }

    @Transactional
    public ActualCostResponse createCost(Long taskId, CreateActualCostRequest request, String username) {
        Task task = getTask(taskId);
        accessService.requireManageAccess(task.getPlan().getProject().getId(), username);
        validateDate(request.costDate(), task.getPlan().getProject().getStartDate());

        ActualCost cost = new ActualCost(task, request.costDate(), request.amount(), request.description());
        return toResponse(costRepository.save(cost));
    }

    @Transactional
    public ActualCostResponse updateCost(Long taskId, Long costId, UpdateActualCostRequest request, String username) {
        Task task = getTask(taskId);
        accessService.requireManageAccess(task.getPlan().getProject().getId(), username);
        ActualCost cost = costRepository.findById(costId)
                .orElseThrow(this::costNotFound);
        if (!taskId.equals(cost.getTask().getId())) {
            throw costNotFound();
        }
        validateDate(request.costDate(), task.getPlan().getProject().getStartDate());
        cost.setCostDate(request.costDate());
        cost.setAmount(request.amount());
        cost.setDescription(request.description());
        return toResponse(costRepository.save(cost));
    }

    @Transactional(readOnly = true)
    public PageResponse<ActualCostResponse> getCostHistory(
            Long taskId, String username, LocalDate fromDate, LocalDate toDate,
            int page, int size, List<String> sort
    ) {
        Task task = getTask(taskId);
        accessService.requireViewAccess(task.getPlan().getProject().getId(), username);
        HistoryPageSupport.validateDates(fromDate, toDate);
        Pageable pageable = HistoryPageSupport.pageable(
                page, size, sort, "costDate", Set.of("costDate", "amount", "id")
        );
        Specification<ActualCost> specification = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("task").get("id"), taskId));
            if (fromDate != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.<LocalDate>get("costDate"), fromDate));
                predicates.add(cb.lessThanOrEqualTo(root.<LocalDate>get("costDate"), toDate));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        Page<ActualCostResponse> result = costRepository.findAll(specification, pageable).map(this::toResponse);
        return PageResponse.from(result);
    }

    private Task getTask(Long taskId) {
        return taskRepository.findById(taskId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Работа не найдена"));
    }

    private ResponseStatusException costNotFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Запись затрат не найдена");
    }

    private void validateDate(LocalDate costDate, LocalDate projectStartDate) {
        if (costDate.isBefore(projectStartDate)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Дата затрат раньше начала проекта");
        }
        if (costDate.isAfter(LocalDate.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Нельзя регистрировать затраты на будущую дату");
        }
    }

    private ActualCostResponse toResponse(ActualCost cost) {
        return new ActualCostResponse(
                cost.getId(), cost.getTask().getId(),
                cost.getCostDate(), cost.getAmount(), cost.getDescription()
        );
    }
}
