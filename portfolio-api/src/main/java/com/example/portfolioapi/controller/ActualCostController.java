package com.example.portfolioapi.controller;

import com.example.portfolioapi.dto.common.PageResponse;
import com.example.portfolioapi.dto.cost.ActualCostResponse;
import com.example.portfolioapi.dto.cost.CreateActualCostRequest;
import com.example.portfolioapi.dto.cost.UpdateActualCostRequest;
import com.example.portfolioapi.service.ActualCostService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/tasks/{taskId}/costs")
@Validated
public class ActualCostController {
    private final ActualCostService costService;

    public ActualCostController(ActualCostService costService) {
        this.costService = costService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ActualCostResponse createCost(
            @PathVariable @Positive Long taskId,
            @Valid @RequestBody CreateActualCostRequest request,
            Authentication authentication
    ) {
        return costService.createCost(taskId, request, authentication.getName());
    }

    @PutMapping("/{costId}")
    public ActualCostResponse updateCost(
            @PathVariable @Positive Long taskId,
            @PathVariable @Positive Long costId,
            @Valid @RequestBody UpdateActualCostRequest request,
            Authentication authentication
    ) {
        return costService.updateCost(taskId, costId, request, authentication.getName());
    }

    @GetMapping
    public PageResponse<ActualCostResponse> getHistory(
            @PathVariable @Positive Long taskId,
            @RequestParam(required = false) LocalDate fromDate,
            @RequestParam(required = false) LocalDate toDate,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(required = false) List<String> sort,
            Authentication authentication
    ) {
        return costService.getCostHistory(
                taskId, authentication.getName(), fromDate, toDate, page, size, sort
        );
    }
}
