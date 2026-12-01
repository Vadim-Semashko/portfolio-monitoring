package com.example.portfolioui.dto.report;

import java.util.List;

public record ReportWarningResponse(
        ReportWarningCode code,
        String message,
        List<Long> affectedProjectIds
) {
}
