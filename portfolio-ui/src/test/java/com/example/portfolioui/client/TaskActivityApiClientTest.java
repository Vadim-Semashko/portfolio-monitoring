package com.example.portfolioui.client;

import com.example.portfolioui.client.query.DateRange;
import com.example.portfolioui.client.query.PageQuery;
import com.example.portfolioui.dto.cost.CreateActualCostRequest;
import com.example.portfolioui.dto.cost.UpdateActualCostRequest;
import com.example.portfolioui.dto.progress.SaveTaskProgressRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.http.client.MockClientHttpRequest;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class TaskActivityApiClientTest {
    private MockRestServiceServer server;
    private ApiRequest api;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl("http://localhost:8081");
        server = MockRestServiceServer.bindTo(builder).build();
        api = new ApiRequest(builder.build());
    }

    @Test
    void readsPaginatedProgressWithPeriodAndSorting() {
        String json = """
                {"content":[{"id":22,"taskId":9,"reportDate":"2026-10-03","completionPercent":25.50}],
                 "page":0,"size":20,"totalElements":1,"totalPages":1,"first":true,"last":true}
                """;
        server.expect(request -> {
            assertEquals("/api/tasks/9/progress", request.getURI().getPath());
            String query = request.getURI().getRawQuery();
            assertTrue(query.contains("fromDate=2026-10-01"));
            assertTrue(query.contains("toDate=2026-10-31"));
            assertTrue(query.contains("page=0"));
            assertTrue(query.contains("sort=reportDate,desc") || query.contains("sort=reportDate%2Cdesc"));
        }).andExpect(method(HttpMethod.GET)).andRespond(withSuccess(json, MediaType.APPLICATION_JSON));

        var result = new TaskProgressApiClient(api).history(9,
                DateRange.between(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 31)),
                PageQuery.of(0, 20, "reportDate,desc"));
        assertEquals(1, result.totalElements());
        assertEquals(0, new BigDecimal("25.50").compareTo(result.content().getFirst().completionPercent()));
        server.verify();
    }

    @Test
    void puttingProgressSendsDateAndPercent() {
        String json = """
                {"id":22,"taskId":9,"reportDate":"2026-10-03","completionPercent":35.00}
                """;
        server.expect(request -> {
            assertEquals("/api/tasks/9/progress", request.getURI().getPath());
            String body = new String(((MockClientHttpRequest) request).getBodyAsBytes(), StandardCharsets.UTF_8);
            assertTrue(body.contains("2026-10-03"));
            assertTrue(body.contains("35.00"));
        }).andExpect(method(HttpMethod.PUT)).andRespond(withSuccess(json, MediaType.APPLICATION_JSON));

        var response = new TaskProgressApiClient(api).save(9,
                new SaveTaskProgressRequest(LocalDate.of(2026, 10, 3), new BigDecimal("35.00")));
        assertEquals(0, new BigDecimal("35.00").compareTo(response.completionPercent()));
        server.verify();
    }

    @Test
    void costCreationAndEditingTargetDifferentEndpoints() {
        String created = """
                {"id":31,"taskId":9,"costDate":"2026-10-03","amount":300.00,"description":"Первоначально"}
                """;
        String updated = """
                {"id":31,"taskId":9,"costDate":"2026-10-04","amount":280.00,"description":"Исправлено"}
                """;
        server.expect(request -> assertEquals("/api/tasks/9/costs", request.getURI().getPath()))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess(created, MediaType.APPLICATION_JSON));
        server.expect(request -> {
                    assertEquals("/api/tasks/9/costs/31", request.getURI().getPath());
                    String body = new String(((MockClientHttpRequest) request).getBodyAsBytes(), StandardCharsets.UTF_8);
                    assertTrue(body.contains("280.00"));
                    assertTrue(body.contains("2026-10-04"));
                }).andExpect(method(HttpMethod.PUT))
                .andRespond(withSuccess(updated, MediaType.APPLICATION_JSON));

        ActualCostApiClient client = new ActualCostApiClient(api);
        var createdResponse = client.create(9, new CreateActualCostRequest(
                LocalDate.of(2026, 10, 3), new BigDecimal("300.00"), "Первоначально"));
        var updatedResponse = client.update(9, createdResponse.id(), new UpdateActualCostRequest(
                LocalDate.of(2026, 10, 4), new BigDecimal("280.00"), "Исправлено"));
        assertEquals(31L, updatedResponse.id());
        assertEquals(0, new BigDecimal("280.00").compareTo(updatedResponse.amount()));
        server.verify();
    }

    @Test
    void readsPaginatedCostsWithPeriod() {
        String json = """
                {"content":[{"id":31,"taskId":9,"costDate":"2026-10-03","amount":280.00,"description":null}],
                 "page":0,"size":20,"totalElements":1,"totalPages":1,"first":true,"last":true}
                """;
        server.expect(request -> {
            assertEquals("/api/tasks/9/costs", request.getURI().getPath());
            String query = request.getURI().getRawQuery();
            assertTrue(query.contains("sort=costDate,desc") || query.contains("sort=costDate%2Cdesc"));
        }).andExpect(method(HttpMethod.GET)).andRespond(withSuccess(json, MediaType.APPLICATION_JSON));

        var result = new ActualCostApiClient(api).history(9, DateRange.all(),
                PageQuery.of(0, 20, "costDate,desc"));
        assertEquals(1, result.totalElements());
        assertEquals(0, new BigDecimal("280.00").compareTo(result.content().getFirst().amount()));
        server.verify();
    }
}
