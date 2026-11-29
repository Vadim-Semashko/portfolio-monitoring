package com.example.portfolioapi.dto.plan;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record UpdateProjectPlanRequest(

        @NotNull
        LocalDate plannedStartDate,

        @NotNull
        LocalDate plannedEndDate

) {
}
