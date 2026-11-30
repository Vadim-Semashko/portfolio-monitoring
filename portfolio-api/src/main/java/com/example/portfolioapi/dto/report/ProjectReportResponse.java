package com.example.portfolioapi.dto.report;

import com.example.portfolioapi.dto.project.ProjectResponse;

import java.time.OffsetDateTime;

import java.util.List;

public record ProjectReportResponse(
        ProjectResponse project,
        ReportCriteriaResponse criteria,
        OffsetDateTime generatedAt,
        List<ProjectReportEntryResponse> entries
) {

    public ProjectReportResponse {
        entries = entries == null ? List.of() : List.copyOf(entries);
    }

}
