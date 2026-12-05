package com.example.portfolioui.view.report;

import com.example.portfolioui.dto.report.ReportFormat;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ReportExportPanelTest {
    @Test
    void keepsSafeFilenameAndStripsPathComponents() {
        assertEquals("report_5.pdf",
                ReportExportPanel.safeFilename("../reports/report 5.pdf", ReportFormat.PDF));
        assertEquals("portfolio.xlsx",
                ReportExportPanel.safeFilename("C:\\temp\\portfolio.xlsx", ReportFormat.XLSX));
    }

    @Test
    void replacesEmptyNameWithNonSensitiveFallback() {
        assertEquals("report.pdf", ReportExportPanel.safeFilename(null, ReportFormat.PDF));
        assertEquals("report.xlsx", ReportExportPanel.safeFilename("../..", ReportFormat.XLSX));
    }
}
