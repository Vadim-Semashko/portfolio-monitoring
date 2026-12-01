package com.example.portfolioui.client;

import com.example.portfolioui.client.query.ApiQuery;
import com.example.portfolioui.client.query.DateRange;
import com.example.portfolioui.client.query.PageQuery;
import com.example.portfolioui.dto.common.PageResponse;
import com.example.portfolioui.dto.forecast.ForecastResponse;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.Objects;

@Component
public class ForecastApiClient {
    private static final ParameterizedTypeReference<PageResponse<ForecastResponse>> PAGE = new ParameterizedTypeReference<>() {};
    private final ApiRequest api;

    public ForecastApiClient(ApiRequest api) { this.api = api; }

    public ForecastResponse calculate(long projectId, LocalDate date) {
        Objects.requireNonNull(date, "Нужна отчётная дата");
        return api.postWithoutBody("/api/projects/{projectId}/forecasts/calculate", ForecastResponse.class,
                uri -> ApiQuery.add(uri, "reportDate", date), projectId);
    }

    public PageResponse<ForecastResponse> history(long projectId, DateRange range, PageQuery page) {
        return api.get("/api/projects/{projectId}/forecasts", PAGE, uri -> {
            ApiQuery.range(uri, range);
            ApiQuery.page(uri, page);
        }, projectId);
    }
}
