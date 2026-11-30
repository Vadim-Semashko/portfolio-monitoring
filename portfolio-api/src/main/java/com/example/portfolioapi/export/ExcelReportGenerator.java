package com.example.portfolioapi.export;

import com.example.portfolioapi.dto.analytics.PortfolioAnalyticsSummaryResponse;
import com.example.portfolioapi.dto.analytics.ProjectAnalyticsResponse;
import com.example.portfolioapi.dto.evm.EarnedValueResponse;
import com.example.portfolioapi.dto.forecast.ForecastResponse;
import com.example.portfolioapi.dto.report.PortfolioReportResponse;
import com.example.portfolioapi.dto.report.PortfolioReportSnapshotResponse;
import com.example.portfolioapi.dto.report.ProjectReportEntryResponse;
import com.example.portfolioapi.dto.report.ProjectReportResponse;
import com.example.portfolioapi.dto.report.ReportCriteriaResponse;
import com.example.portfolioapi.dto.report.ReportWarningResponse;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class ExcelReportGenerator {
    public byte[] generate(ProjectReportResponse report) {
        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet("Отчёт проекта");
            Styles styles = new Styles(wb);
            int r = 0;
            r = text(sheet, r, "Аналитический отчёт по проекту", styles.title);
            r = text(sheet, r, "Проект: " + report.project().name() + " (ID " + report.project().id() + ")", null);
            r = text(sheet, r, "Портфель: " + report.project().portfolioName(), null);
            r = text(sheet, r, "Руководитель: " + report.project().managerName(), null);
            r = text(sheet, r, "Статус: " + report.project().status(), null);
            r = text(sheet, r, "Период: " + criteria(report.criteria()), null);
            r = text(sheet, r, "Сформирован: " + report.generatedAt(), null);
            r++;
            String[] headers = {"Отчётная дата", "BAC", "PV", "EV", "AC", "CV", "SV", "CPI", "SPI", "EAC",
                    "Плановое начало", "Плановое завершение", "Плановая длительность, дни", "Прогнозная длительность, дни",
                    "Прогнозное завершение", "Предупреждения"};
            header(sheet, r++, headers, styles.header);
            for (ProjectReportEntryResponse entry : report.entries()) {
                Row row = sheet.createRow(r++);
                EarnedValueResponse e = entry.evm();
                ForecastResponse f = entry.forecast();
                str(row, 0, entry.reportDate().toString());
                num(row, 1, e.bac());
                num(row, 2, e.pv());
                num(row, 3, e.ev());
                num(row, 4, e.ac());
                num(row, 5, e.cv());
                num(row, 6, e.sv());
                num(row, 7, e.cpi());
                num(row, 8, e.spi());
                num(row, 9, f == null ? null : f.eac());
                str(row, 10, date(e.plannedStartDate()));
                str(row, 11, date(e.plannedEndDate()));
                num(row, 12, f == null ? null : f.plannedDuration());
                num(row, 13, f == null ? null : f.estimatedDuration());
                str(row, 14, f == null ? null : date(f.estimatedEndDate()));
                str(row, 15, warnings(e, f));
            }
            auto(sheet, headers.length);
            wb.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("Не удалось сформировать XLSX-отчёт проекта", e);
        }
    }

    public byte[] generate(PortfolioReportResponse report) {
        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Styles styles = new Styles(wb);
            Sheet summary = wb.createSheet("Сводка");
            int r = 0;
            r = text(summary, r, "Аналитический отчёт по портфелю", styles.title);
            r = text(summary, r, "Портфель: " + report.portfolio().name() + " (ID " + report.portfolio().id() + ")", null);
            r = text(summary, r, "Руководитель: " + report.portfolio().managerName(), null);
            r = text(summary, r, "Период: " + criteria(report.criteria()), null);
            r = text(summary, r, "Сформирован: " + report.generatedAt(), null);
            r++;
            String[] sh = {"Отчётная дата", "Проектов", "С EVM", "Без EVM", "Проблемных", "С прогнозом", "EVM без прогноза",
                    "BAC", "PV", "EV", "AC", "CV", "SV", "CPI", "SPI", "Суммарный EAC"};
            header(summary, r++, sh, styles.header);
            Sheet projects = wb.createSheet("Проекты");
            String[] ph = {"Отчётная дата", "ID проекта", "Проект", "Руководитель", "Статус", "EVM доступен", "BAC", "PV", "EV", "AC",
                    "CV", "SV", "CPI", "SPI", "EAC", "Прогнозное завершение", "Предупреждения"};
            header(projects, 0, ph, styles.header);
            int pr = 1;
            for (PortfolioReportSnapshotResponse snap : report.snapshots()) {
                Row sr = summary.createRow(r++);
                summaryRow(sr, snap.reportDate().toString(), snap.summary());
                for (ProjectAnalyticsResponse p : snap.projects()) {
                    Row row = projects.createRow(pr++);
                    EarnedValueResponse e = p.evm();
                    ForecastResponse f = p.forecast();
                    str(row, 0, snap.reportDate().toString());
                    num(row, 1, p.project().id());
                    str(row, 2, p.project().name());
                    str(row, 3, p.project().managerName());
                    str(row, 4, p.project().status().name());
                    str(row, 5, e == null ? "Нет" : "Да");
                    num(row, 6, e == null ? null : e.bac());
                    num(row, 7, e == null ? null : e.pv());
                    num(row, 8, e == null ? null : e.ev());
                    num(row, 9, e == null ? null : e.ac());
                    num(row, 10, e == null ? null : e.cv());
                    num(row, 11, e == null ? null : e.sv());
                    num(row, 12, e == null ? null : e.cpi());
                    num(row, 13, e == null ? null : e.spi());
                    num(row, 14, f == null ? null : f.eac());
                    str(row, 15, f == null ? null : date(f.estimatedEndDate()));
                    str(row, 16, warnings(e, f));
                }
            }
            Sheet warningSheet = wb.createSheet("Предупреждения");
            header(warningSheet, 0, new String[]{"Код", "Описание", "ID затронутых проектов"}, styles.header);
            int wr = 1;
            for (ReportWarningResponse w : report.warnings()) {
                Row row = warningSheet.createRow(wr++);
                str(row, 0, w.code().name());
                str(row, 1, w.message());
                str(row, 2, w.affectedProjectIds().toString());
            }
            auto(summary, sh.length);
            auto(projects, ph.length);
            auto(warningSheet, 3);
            wb.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("Не удалось сформировать XLSX-отчёт портфеля", e);
        }
    }

    private void summaryRow(Row row, String date, PortfolioAnalyticsSummaryResponse s) {
        str(row, 0, date);
        num(row, 1, s.totalProjects());
        num(row, 2, s.projectsWithEvm());
        num(row, 3, s.projectsWithoutEvm());
        num(row, 4, s.problematicProjects());
        num(row, 5, s.projectsWithForecast());
        num(row, 6, s.projectsWithEvmWithoutForecast());
        if (s.evm() != null) {
            num(row, 7, s.evm().bac());
            num(row, 8, s.evm().pv());
            num(row, 9, s.evm().ev());
            num(row, 10, s.evm().ac());
            num(row, 11, s.evm().cv());
            num(row, 12, s.evm().sv());
            num(row, 13, s.evm().cpi());
            num(row, 14, s.evm().spi());
        }
        num(row, 15, s.forecast() == null ? null : s.forecast().eacTotal());
    }

    private int text(Sheet s, int i, String value, CellStyle style) {
        Row r = s.createRow(i);
        Cell c = r.createCell(0);
        c.setCellValue(value == null ? "" : value);
        if (style != null) c.setCellStyle(style);
        return i + 1;
    }

    private void header(Sheet s, int i, String[] values, CellStyle style) {
        Row r = s.createRow(i);
        for (int c = 0; c < values.length; c++) {
            Cell x = r.createCell(c);
            x.setCellValue(values[c]);
            x.setCellStyle(style);
        }
    }

    private void str(Row r, int i, String v) {
        if (v != null) r.createCell(i).setCellValue(v);
    }

    private void num(Row r, int i, Number v) {
        if (v != null) r.createCell(i).setCellValue(v.doubleValue());
    }

    private void num(Row r, int i, BigDecimal v) {
        if (v != null) r.createCell(i).setCellValue(v.doubleValue());
    }

    private String date(Object v) {
        return v == null ? null : v.toString();
    }

    private String warnings(EarnedValueResponse e, ForecastResponse f) {
        List<String> v = new ArrayList<>();
        if (e != null) e.warnings().forEach(x -> v.add(x.code() + " — " + x.message()));
        if (f != null) f.warnings().forEach(x -> v.add(x.code() + " — " + x.message()));
        return String.join("; ", v);
    }

    private String criteria(ReportCriteriaResponse c) {
        return c.reportDate() != null ? c.reportDate().toString() : c.fromDate() + " — " + c.toDate();
    }

    private void auto(Sheet s, int n) {
        for (int i = 0; i < n; i++) {
            s.autoSizeColumn(i);
            s.setColumnWidth(i, Math.min(s.getColumnWidth(i) + 512, 14000));
        }
    }

    private static final class Styles {
        final CellStyle title, header;

        Styles(Workbook w) {
            Font tf = w.createFont();
            tf.setBold(true);
            tf.setFontHeightInPoints((short) 16);
            title = w.createCellStyle();
            title.setFont(tf);
            Font hf = w.createFont();
            hf.setBold(true);
            header = w.createCellStyle();
            header.setFont(hf);
            header.setWrapText(true);
        }
    }
}
