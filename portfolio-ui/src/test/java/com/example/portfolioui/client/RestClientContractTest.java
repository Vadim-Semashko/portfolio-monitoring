package com.example.portfolioui.client;

import com.example.portfolioui.client.query.PageQuery;
import com.example.portfolioui.client.query.PortfolioAnalyticsQuery;
import com.example.portfolioui.client.query.ReportSelection;
import com.example.portfolioui.dto.project.ProjectStatus;
import com.example.portfolioui.dto.report.ReportFormat;
import com.example.portfolioui.dto.user.UpdateUserRequest;
import com.example.portfolioui.dto.user.UserRole;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.mock.http.client.MockClientHttpRequest;
import org.springframework.web.client.RestClient;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class RestClientContractTest {

    private MockRestServiceServer server;
    private ApiRequest api;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl("http://localhost:8081");
        server = MockRestServiceServer.bindTo(builder).build();
        api = new ApiRequest(builder.build());
    }

    @Test
    void userPageReadsGenericItemsAndKeepsFilters() {
        String response = """
                {
                  "content": [{"id": 5, "username": "manager", "fullName": "Manager",
                               "email": "manager@example.com", "role": "PORTFOLIO_MANAGER", "active": true}],
                  "page": 0, "size": 20, "totalElements": 1,
                  "totalPages": 1, "first": true, "last": true
                }
                """;
        server.expect(request -> {
                    assertEquals("/api/admin/users", request.getURI().getPath());
                    String query = request.getURI().getQuery();
                    assertTrue(query.contains("role=PORTFOLIO_MANAGER"));
                    assertTrue(query.contains("active=true"));
                    assertTrue(query.contains("sort=username,asc"));
                    assertTrue(query.contains("size=20"));
                })
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess(response, MediaType.APPLICATION_JSON));

        var result = new UserApiClient(api).find("man", UserRole.PORTFOLIO_MANAGER, true,
                PageQuery.of(0, 20, "username,asc"));

        assertEquals(1, result.totalElements());
        assertEquals(UserRole.PORTFOLIO_MANAGER, result.content().getFirst().role());
        server.verify();
    }

    @Test
    void patchUpdatesUserWithoutSendingNullEmail() {
        String response = """
                {"id":5,"username":"manager","fullName":"Updated","email":"m@example.com",
                 "role":"PORTFOLIO_MANAGER","active":true}
                """;
        server.expect(request -> {
                    assertEquals("/api/admin/users/5", request.getURI().getPath());
                    String body = new String(((MockClientHttpRequest) request).getBodyAsBytes(), StandardCharsets.UTF_8);
                    assertTrue(body.contains("Updated"));
                    assertFalse(body.contains("email"));
                })
                .andExpect(method(HttpMethod.PATCH))
                .andRespond(withSuccess(response, MediaType.APPLICATION_JSON));

        var result = new UserApiClient(api).update(5, new UpdateUserRequest("Updated", null));
        assertEquals("Updated", result.fullName());
        server.verify();
    }

    @Test
    void analyticsReadsNestedGenericPageAndDate() {
        String response = """
                {
                  "portfolio":{"id":6,"name":"P","description":null,"managerId":10,
                    "managerName":"Boss","createdAt":"2026-01-01T00:00:00Z"},
                  "reportDate":"2026-11-30",
                  "summary":{"totalProjects":0,"projectsWithEvm":0,"projectsWithoutEvm":0,
                    "problematicProjects":0,"projectsWithForecast":0,"projectsWithEvmWithoutForecast":0,
                    "evm":null,"forecast":null},
                  "projects":{"content":[],"page":0,"size":20,"totalElements":0,
                    "totalPages":0,"first":true,"last":true}
                }
                """;
        server.expect(request -> {
                    assertEquals("/api/portfolios/6/analytics", request.getURI().getPath());
                    assertTrue(request.getURI().getQuery().contains("reportDate=2026-11-30"));
                })
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess(response, MediaType.APPLICATION_JSON));

        var result = new AnalyticsApiClient(api).portfolio(6,
                PortfolioAnalyticsQuery.on(LocalDate.of(2026, 11, 30)));
        assertEquals(2026, result.portfolio().createdAt().getYear());
        assertTrue(result.projects().content().isEmpty());
        server.verify();
    }

    @Test
    void exportDownloadsBytesRatherThanDeserializingJson() {
        byte[] pdf = "%PDF-1.4-TEST".getBytes(StandardCharsets.US_ASCII);
        server.expect(request -> {
                    assertEquals("/api/projects/8/reports/export", request.getURI().getPath());
                    assertTrue(request.getURI().getQuery().contains("format=PDF"));
                    assertTrue(request.getHeaders().getAccept().contains(MediaType.APPLICATION_PDF));
                })
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess(pdf, MediaType.APPLICATION_PDF));

        var file = new ReportApiClient(api).exportProject(8,
                ReportSelection.on(LocalDate.of(2026, 11, 30)), ReportFormat.PDF);
        assertArrayEquals(pdf, file.content());
        assertEquals("portfolio-report.pdf", file.filename());
        server.verify();
    }

    @Test
    void projectStatusDeserializesAsEnumAndDatesAreLocalDate() {
        String response = """
                {"id":5,"portfolioId":6,"portfolioName":"P","managerId":10,
                 "managerName":"Boss","name":"Project","description":null,
                 "startDate":"2026-01-01","endDate":"2026-12-31","status":"COMPLETED"}
                """;
        server.expect(requestTo("http://localhost:8081/api/projects/5"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess(response, MediaType.APPLICATION_JSON));

        var project = new ProjectApiClient(api).get(5);
        assertEquals(ProjectStatus.COMPLETED, project.status());
        assertEquals(LocalDate.of(2026, 12, 31), project.endDate());
        server.verify();
    }
}
