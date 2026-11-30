package com.example.portfolioapi.dto.report;

import java.util.List;

public record ReportWarningResponse(
        ReportWarningCode code,
        String message,
        List<Long> affectedProjectIds
) {

    public ReportWarningResponse {
        affectedProjectIds = affectedProjectIds == null ? List.of() : List.copyOf(affectedProjectIds);
    }
    
}
