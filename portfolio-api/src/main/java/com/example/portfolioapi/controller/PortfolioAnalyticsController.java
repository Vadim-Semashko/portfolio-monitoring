package com.example.portfolioapi.controller;

import com.example.portfolioapi.dto.analytics.PortfolioAnalyticsResponse;
import com.example.portfolioapi.entity.ProjectStatus;
import com.example.portfolioapi.service.AnalyticsService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/portfolios/{portfolioId}/analytics")
public class PortfolioAnalyticsController {

    private final AnalyticsService analyticsService;

    public PortfolioAnalyticsController(AnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @GetMapping
    public PortfolioAnalyticsResponse getAnalytics(
            @PathVariable Long portfolioId,
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate reportDate,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Long managerId,
            @RequestParam(required = false) ProjectStatus projectStatus,
            @RequestParam(defaultValue = "false") boolean problematicOnly,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) List<String> sort,
            Authentication authentication
    ) {
        return analyticsService.getPortfolioAnalytics(
                portfolioId,
                reportDate,
                authentication.getName(),
                search,
                managerId,
                projectStatus,
                problematicOnly,
                page,
                size,
                sort
        );
    }
}
