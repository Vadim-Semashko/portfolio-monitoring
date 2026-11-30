package com.example.portfolioapi.dto.evm;

public record ProjectAssessmentResponse(
        CostDeviationStatus costDeviation,
        ScheduleDeviationStatus scheduleDeviation,
        IndexAssessment cpiAssessment,
        IndexAssessment spiAssessment,
        boolean problematic
) {
}
