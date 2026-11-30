package com.example.portfolioapi.dto.analytics;

import java.math.BigDecimal;

public record PortfolioEvmSummaryResponse(
        BigDecimal bac,
        BigDecimal pv,
        BigDecimal ev,
        BigDecimal ac,
        BigDecimal cv,
        BigDecimal sv,
        BigDecimal cpi,
        BigDecimal spi
) {
}
