package com.example.portfolioapi.dto.report;

import com.example.portfolioapi.dto.portfolio.PortfolioResponse;

import java.time.OffsetDateTime;
import java.util.List;

public record PortfolioReportResponse(
        PortfolioResponse portfolio,
        ReportCriteriaResponse criteria,
        OffsetDateTime generatedAt,
        List<PortfolioReportSnapshotResponse> snapshots,
        List<ReportWarningResponse> warnings
) {

    public PortfolioReportResponse {
        snapshots = snapshots == null ? List.of() : List.copyOf(snapshots);
        warnings = warnings == null ? List.of() : List.copyOf(warnings);
    }

}
