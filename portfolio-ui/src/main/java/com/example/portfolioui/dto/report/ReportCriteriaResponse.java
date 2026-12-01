package com.example.portfolioui.dto.report;

import java.time.LocalDate;

public record ReportCriteriaResponse(
        LocalDate reportDate,
        LocalDate fromDate,
        LocalDate toDate
) {
}
