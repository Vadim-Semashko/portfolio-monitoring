package com.example.portfolioapi.service;

import com.example.portfolioapi.dto.report.PortfolioReportResponse;
import com.example.portfolioapi.dto.report.ProjectReportResponse;
import com.example.portfolioapi.dto.report.ReportCriteriaResponse;
import com.example.portfolioapi.dto.report.ReportFormat;
import com.example.portfolioapi.export.ExcelReportGenerator;
import com.example.portfolioapi.export.PdfReportGenerator;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;

@Service
public class ReportExportService {
    private static final MediaType PDF = MediaType.parseMediaType("application/pdf");
    private static final MediaType XLSX = MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
    private final PdfReportGenerator pdf = new PdfReportGenerator();
    private final ExcelReportGenerator excel = new ExcelReportGenerator();

    public ExportedReport export(ProjectReportResponse report, ReportFormat format) {
        String name = "project-" + report.project().id() + "-report-" + period(report.criteria());
        return format == ReportFormat.PDF
                ? new ExportedReport(pdf.generate(report), PDF, name + ".pdf")
                : new ExportedReport(excel.generate(report), XLSX, name + ".xlsx");
    }

    public ExportedReport export(PortfolioReportResponse report, ReportFormat format) {
        String name = "portfolio-" + report.portfolio().id() + "-report-" + period(report.criteria());
        return format == ReportFormat.PDF
                ? new ExportedReport(pdf.generate(report), PDF, name + ".pdf")
                : new ExportedReport(excel.generate(report), XLSX, name + ".xlsx");
    }

    private String period(ReportCriteriaResponse c) {
        return c.reportDate() != null ? c.reportDate().toString() : c.fromDate() + "-" + c.toDate();
    }
}
