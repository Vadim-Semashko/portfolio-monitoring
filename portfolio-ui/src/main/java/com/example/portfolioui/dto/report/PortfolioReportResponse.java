package com.example.portfolioui.dto.report;

import com.example.portfolioui.dto.portfolio.PortfolioResponse;
import java.time.OffsetDateTime;
import java.util.List;

public record PortfolioReportResponse(
        PortfolioResponse portfolio,
        ReportCriteriaResponse criteria,
        OffsetDateTime generatedAt,
        List<PortfolioReportSnapshotResponse> snapshots,
        List<ReportWarningResponse> warnings
) {
}
