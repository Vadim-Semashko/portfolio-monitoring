package com.example.portfolioui.dto.evm;

public record ProjectAssessmentResponse(
        CostDeviationStatus costDeviation,
        ScheduleDeviationStatus scheduleDeviation,
        IndexAssessment cpiAssessment,
        IndexAssessment spiAssessment,
        Boolean problematic
) {
}
