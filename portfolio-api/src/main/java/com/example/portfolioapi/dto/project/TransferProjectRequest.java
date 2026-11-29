package com.example.portfolioapi.dto.project;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record TransferProjectRequest(

        @NotNull
        @Positive
        Long targetPortfolioId

) {
}
