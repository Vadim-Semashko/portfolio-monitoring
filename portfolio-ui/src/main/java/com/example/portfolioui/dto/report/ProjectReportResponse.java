package com.example.portfolioui.dto.report;

import com.example.portfolioui.dto.project.ProjectResponse;
import java.time.OffsetDateTime;
import java.util.List;

public record ProjectReportResponse(
        ProjectResponse project,
        ReportCriteriaResponse criteria,
        OffsetDateTime generatedAt,
        List<ProjectReportEntryResponse> entries
) {
}
