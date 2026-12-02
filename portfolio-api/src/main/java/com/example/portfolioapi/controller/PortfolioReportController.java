package com.example.portfolioapi.controller;

import com.example.portfolioapi.dto.report.PortfolioReportResponse;
import com.example.portfolioapi.dto.report.ReportFormat;
import com.example.portfolioapi.service.ExportedReport;
import com.example.portfolioapi.service.ReportExportService;
import com.example.portfolioapi.service.ReportService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

@RestController
@RequestMapping("/api/portfolios/{portfolioId}/reports")
public class PortfolioReportController {
    private final ReportService reports;
    private final ReportExportService exports;

    public PortfolioReportController(ReportService reports, ReportExportService exports) {
        this.reports = reports;
        this.exports = exports;
    }

    @GetMapping
    public PortfolioReportResponse get(@PathVariable Long portfolioId,
                                       @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate reportDate,
                                       @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
                                       @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
                                       Authentication auth) {
        return reports.getPortfolioReport(portfolioId, reportDate, fromDate, toDate, auth.getName());
    }

    @GetMapping("/export")
    public ResponseEntity<byte[]> export(@PathVariable Long portfolioId,
                                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate reportDate,
                                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
                                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
                                         @RequestParam ReportFormat format, Authentication auth) {
        PortfolioReportResponse report = reports.getPortfolioReport(portfolioId, reportDate, fromDate, toDate, auth.getName());
        return file(exports.export(report, format));
    }

    private ResponseEntity<byte[]> file(ExportedReport file) {
        return ResponseEntity.ok().contentType(file.contentType())
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(file.filename(), StandardCharsets.UTF_8).build().toString())
                .body(file.content());
    }
}
