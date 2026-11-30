package com.example.portfolioapi.service;

import com.example.portfolioapi.dto.portfolio.PortfolioResponse;
import com.example.portfolioapi.dto.project.ProjectResponse;
import com.example.portfolioapi.dto.report.PortfolioReportResponse;
import com.example.portfolioapi.dto.report.ProjectReportResponse;
import com.example.portfolioapi.dto.report.ReportCriteriaResponse;
import com.example.portfolioapi.dto.report.ReportFormat;
import com.example.portfolioapi.entity.ProjectStatus;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

class ReportExportServiceTest {
    private final ReportExportService service = new ReportExportService();

    @Test
    void projectReportCanBeExportedToPdfAndXlsx() {
        ProjectReportResponse report = new ProjectReportResponse(new ProjectResponse(5L, 10L, "Portfolio", 20L, "Manager", "Project", null,
                LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31), ProjectStatus.IN_PROGRESS),
                new ReportCriteriaResponse(LocalDate.of(2026, 11, 30), null, null), OffsetDateTime.now(), List.of());
        ExportedReport pdf = service.export(report, ReportFormat.PDF), xlsx = service.export(report, ReportFormat.XLSX);
        Assertions.assertTrue(new String(pdf.content(), 0, 4, StandardCharsets.ISO_8859_1).startsWith("%PDF"));
        Assertions.assertTrue(pdf.filename().endsWith(".pdf"));
        Assertions.assertEquals('P', (char) xlsx.content()[0]);
        Assertions.assertEquals('K', (char) xlsx.content()[1]);
        Assertions.assertTrue(xlsx.filename().endsWith(".xlsx"));
    }

    @Test
    void portfolioReportCanBeExportedToPdfAndXlsx() {
        PortfolioReportResponse report = new PortfolioReportResponse(new PortfolioResponse(10L, 20L, "Manager", "Portfolio", null, OffsetDateTime.now()),
                new ReportCriteriaResponse(null, LocalDate.of(2026, 1, 1), LocalDate.of(2026, 11, 30)), OffsetDateTime.now(), List.of(), List.of());
        ExportedReport pdf = service.export(report, ReportFormat.PDF), xlsx = service.export(report, ReportFormat.XLSX);
        Assertions.assertTrue(new String(pdf.content(), 0, 4, StandardCharsets.ISO_8859_1).startsWith("%PDF"));
        Assertions.assertEquals('P', (char) xlsx.content()[0]);
        Assertions.assertEquals('K', (char) xlsx.content()[1]);
    }
}
