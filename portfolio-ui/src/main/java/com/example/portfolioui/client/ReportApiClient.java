package com.example.portfolioui.client;

import com.example.portfolioui.client.query.ApiQuery;
import com.example.portfolioui.client.query.ReportSelection;
import com.example.portfolioui.dto.report.PortfolioReportResponse;
import com.example.portfolioui.dto.report.ProjectReportResponse;
import com.example.portfolioui.dto.report.ReportFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

import java.util.Objects;

@Component
public class ReportApiClient {
    private static final MediaType XLSX_MEDIA_TYPE = MediaType.parseMediaType(
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
    );
    private final ApiRequest api;

    public ReportApiClient(ApiRequest api) { this.api = api; }

    public ProjectReportResponse project(long projectId, ReportSelection selection) {
        Objects.requireNonNull(selection);
        return api.get("/api/projects/{projectId}/reports", ProjectReportResponse.class,
                uri -> ApiQuery.report(uri, selection), projectId);
    }

    public PortfolioReportResponse portfolio(long portfolioId, ReportSelection selection) {
        Objects.requireNonNull(selection);
        return api.get("/api/portfolios/{portfolioId}/reports", PortfolioReportResponse.class,
                uri -> ApiQuery.report(uri, selection), portfolioId);
    }

    public ExportedReport exportProject(long projectId, ReportSelection selection, ReportFormat format) {
        return download("/api/projects/{projectId}/reports/export", projectId, selection, format);
    }

    public ExportedReport exportPortfolio(long portfolioId, ReportSelection selection, ReportFormat format) {
        return download("/api/portfolios/{portfolioId}/reports/export", portfolioId, selection, format);
    }

    private ExportedReport download(String path, long id, ReportSelection selection, ReportFormat format) {
        Objects.requireNonNull(selection);
        Objects.requireNonNull(format);
        MediaType contentType = format == ReportFormat.PDF ? MediaType.APPLICATION_PDF : XLSX_MEDIA_TYPE;
        ResponseEntity<byte[]> response = api.download(path, contentType, uri -> {
            ApiQuery.report(uri, selection);
            ApiQuery.add(uri, "format", format);
        }, id);
        byte[] bytes = response.getBody();
        if (bytes == null || bytes.length == 0) {
            throw new IllegalStateException("API вернул пустой файл отчёта");
        }
        HttpHeaders headers = response.getHeaders();
        String filename = headers.getContentDisposition().getFilename();
        if (filename == null || filename.isBlank()) {
            filename = "portfolio-report." + format.name().toLowerCase(java.util.Locale.ROOT);
        }
        return new ExportedReport(bytes, filename, contentType);
    }

    /** Бинарные данные передаются только по запросу пользователя, например StreamResource Vaadin. */
    public record ExportedReport(byte[] content, String filename, MediaType mediaType) {
    }
}
