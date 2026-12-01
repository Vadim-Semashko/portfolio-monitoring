package com.example.portfolioui.client;

import com.example.portfolioui.client.query.ApiQuery;
import com.example.portfolioui.client.query.DateRange;
import com.example.portfolioui.client.query.PageQuery;
import com.example.portfolioui.dto.common.PageResponse;
import com.example.portfolioui.dto.evm.EarnedValueResponse;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.Objects;

@Component
public class EarnedValueApiClient {
    private static final ParameterizedTypeReference<PageResponse<EarnedValueResponse>> PAGE = new ParameterizedTypeReference<>() {};
    private final ApiRequest api;

    public EarnedValueApiClient(ApiRequest api) { this.api = api; }

    public EarnedValueResponse calculate(long projectId, LocalDate date) {
        Objects.requireNonNull(date, "Нужна отчётная дата");
        return api.postWithoutBody("/api/projects/{projectId}/evm/calculate", EarnedValueResponse.class,
                uri -> ApiQuery.add(uri, "reportDate", date), projectId);
    }

    public PageResponse<EarnedValueResponse> history(long projectId, DateRange range, PageQuery page) {
        return api.get("/api/projects/{projectId}/evm/history", PAGE, uri -> {
            ApiQuery.range(uri, range);
            ApiQuery.page(uri, page);
        }, projectId);
    }
}
