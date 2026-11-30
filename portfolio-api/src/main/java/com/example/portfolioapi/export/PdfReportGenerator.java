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
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.font.PDType0Font;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

public class PdfReportGenerator {
    public byte[] generate(ProjectReportResponse report) {
        return create(canvas -> {
            canvas.heading("Аналитический отчёт по проекту", 17);
            canvas.line("Проект: " + report.project().name() + " (ID " + report.project().id() + ")", true, 11);
            canvas.line("Портфель: " + report.project().portfolioName(), false, 9);
            canvas.line("Руководитель: " + report.project().managerName(), false, 9);
            canvas.line("Статус: " + report.project().status(), false, 9);
            canvas.line("Период: " + criteria(report.criteria()), false, 9);
            canvas.line("Сформирован: " + report.generatedAt(), false, 8);
            canvas.space(8);
            for (ProjectReportEntryResponse entry : report.entries()) {
                canvas.heading("Отчётная дата: " + entry.reportDate(), 12);
                evm(canvas, entry.evm());
                forecast(canvas, entry.forecast());
                canvas.space(8);
            }
        });
    }

    public byte[] generate(PortfolioReportResponse report) {
        return create(canvas -> {
            canvas.heading("Аналитический отчёт по портфелю", 17);
            canvas.line("Портфель: " + report.portfolio().name() + " (ID " + report.portfolio().id() + ")", true, 11);
            canvas.line("Руководитель: " + report.portfolio().managerName(), false, 9);
            canvas.line("Период: " + criteria(report.criteria()), false, 9);
            canvas.line("Сформирован: " + report.generatedAt(), false, 8);
            if (!report.warnings().isEmpty()) {
                canvas.heading("Предупреждения отчёта", 12);
                for (ReportWarningResponse warning : report.warnings()) {
                    canvas.paragraph(warning.code() + ": " + warning.message()
                            + (warning.affectedProjectIds().isEmpty() ? "" : " Проекты: " + warning.affectedProjectIds()), 8);
                }
            }
            for (PortfolioReportSnapshotResponse snapshot : report.snapshots()) {
                canvas.heading("Сводка на " + snapshot.reportDate(), 13);
                summary(canvas, snapshot.summary());
                for (ProjectAnalyticsResponse project : snapshot.projects()) {
                    canvas.line("Проект: " + project.project().name() + " (ID " + project.project().id()
                            + ") — " + project.project().status(), true, 9);
                    if (project.evm() == null) canvas.line("Расчёт EVM отсутствует на эту дату.", false, 8);
                    else {
                        evm(canvas, project.evm());
                        forecast(canvas, project.forecast());
                    }
                }
                canvas.space(8);
            }
        });
    }

    private byte[] create(PdfContent content) {
        try (PDDocument document = new PDDocument(); ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            Canvas canvas = new Canvas(document);
            content.write(canvas);
            canvas.close();
            document.save(output);
            return output.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("Не удалось сформировать PDF-отчёт", e);
        }
    }

    private void evm(Canvas c, EarnedValueResponse v) throws IOException {
        c.line("BAC: " + val(v.bac()) + " | PV: " + val(v.pv()) + " | EV: " + val(v.ev()), false, 8);
        c.line("AC: " + val(v.ac()) + " | CV: " + val(v.cv()) + " | SV: " + val(v.sv()), false, 8);
        c.line("CPI: " + val(v.cpi()) + " | SPI: " + val(v.spi()), false, 8);
        if (!v.warnings().isEmpty()) c.paragraph("Предупреждения EVM: " + v.warnings().stream()
                .map(w -> w.code() + " — " + w.message()).toList(), 8);
    }

    private void forecast(Canvas c, ForecastResponse f) throws IOException {
        if (f == null) {
            c.line("Прогноз отсутствует.", false, 8);
            return;
        }
        c.line("EAC: " + val(f.eac()) + " | Плановая длительность: " + val(f.plannedDuration())
                + " дней | Прогнозная длительность: " + val(f.estimatedDuration()) + " дней", false, 8);
        c.line("Плановое завершение: " + val(f.plannedEndDate())
                + " | Прогнозное завершение: " + val(f.estimatedEndDate()), false, 8);
        if (!f.warnings().isEmpty()) c.paragraph("Предупреждения прогноза: " + f.warnings().stream()
                .map(w -> w.code() + " — " + w.message()).toList(), 8);
    }

    private void summary(Canvas c, PortfolioAnalyticsSummaryResponse s) throws IOException {
        c.line("Проектов: " + s.totalProjects() + " | С EVM: " + s.projectsWithEvm()
                + " | Без EVM: " + s.projectsWithoutEvm() + " | Проблемных: " + s.problematicProjects(), false, 8);
        if (s.evm() != null) {
            c.line("BAC: " + val(s.evm().bac()) + " | PV: " + val(s.evm().pv()) + " | EV: " + val(s.evm().ev())
                    + " | AC: " + val(s.evm().ac()), false, 8);
            c.line("CV: " + val(s.evm().cv()) + " | SV: " + val(s.evm().sv())
                    + " | CPI: " + val(s.evm().cpi()) + " | SPI: " + val(s.evm().spi()), false, 8);
        }
        if (s.forecast() != null) c.line("Суммарный EAC: " + val(s.forecast().eacTotal()), false, 8);
    }

    private String criteria(ReportCriteriaResponse c) {
        return c.reportDate() != null ? c.reportDate().toString() : c.fromDate() + " — " + c.toDate();
    }

    private String val(Object value) {
        return value == null ? "не рассчитано" : value.toString();
    }

    @FunctionalInterface
    private interface PdfContent {
        void write(Canvas canvas) throws IOException;
    }

    private static final class Canvas {
        private static final float LEFT = 48, TOP = 790, BOTTOM = 48, WIDTH = 500;
        private final PDDocument document;
        private final PDFont regular, bold;
        private PDPageContentStream stream;
        private float y;

        Canvas(PDDocument document) throws IOException {
            this.document = document;
            try (InputStream r = font("/fonts/DejaVuSans.ttf"); InputStream b = font("/fonts/DejaVuSans-Bold.ttf")) {
                regular = PDType0Font.load(document, r);
                bold = PDType0Font.load(document, b);
            }
            newPage();
        }

        private InputStream font(String name) {
            InputStream in = PdfReportGenerator.class.getResourceAsStream(name);
            if (in == null) throw new IllegalStateException("Не найден PDF-шрифт " + name);
            return in;
        }

        void heading(String text, float size) throws IOException {
            space(4);
            line(text, true, size);
            space(4);
        }

        void paragraph(String text, float size) throws IOException {
            for (String s : wrap(text, regular, size)) line(s, false, size);
        }

        void line(String text, boolean isBold, float size) throws IOException {
            PDFont font = isBold ? bold : regular;
            for (String part : wrap(text == null ? "" : text, font, size)) {
                ensure(size + 5);
                stream.beginText();
                stream.setFont(font, size);
                stream.newLineAtOffset(LEFT, y);
                stream.showText(part);
                stream.endText();
                y -= size + 5;
            }
        }

        private List<String> wrap(String text, PDFont font, float size) throws IOException {
            List<String> lines = new ArrayList<>();
            StringBuilder current = new StringBuilder();
            for (String word : text.split("\\s+")) {
                String candidate = current.isEmpty() ? word : current + " " + word;
                if (!current.isEmpty() && font.getStringWidth(candidate) / 1000f * size > WIDTH) {
                    lines.add(current.toString());
                    current = new StringBuilder(word);
                } else current = new StringBuilder(candidate);
            }
            if (!current.isEmpty()) lines.add(current.toString());
            return lines;
        }

        void space(float amount) {
            y -= amount;
        }

        private void ensure(float amount) throws IOException {
            if (y - amount < BOTTOM) newPage();
        }

        private void newPage() throws IOException {
            if (stream != null) stream.close();
            PDPage page = new PDPage(PDRectangle.A4);
            document.addPage(page);
            stream = new PDPageContentStream(document, page);
            y = TOP;
        }

        void close() throws IOException {
            if (stream != null) {
                stream.close();
                stream = null;
            }
        }
    }
}
