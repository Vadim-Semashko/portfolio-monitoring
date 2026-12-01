package com.example.portfolioui.dto.progress;

import java.math.BigDecimal;
import java.time.LocalDate;

public record SaveTaskProgressRequest(
        LocalDate reportDate,
        BigDecimal completionPercent
) {
}
