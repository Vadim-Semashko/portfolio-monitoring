package com.example.portfolioapi.dto.report;

import java.time.LocalDate;

public record ReportCriteriaResponse(
        LocalDate reportDate,
        LocalDate fromDate,
        LocalDate toDate
) {
}
