package com.example.portfolioui.view.report;

import com.example.portfolioui.client.ReportApiClient.ExportedReport;
import com.example.portfolioui.dto.report.ReportFormat;
import com.example.portfolioui.ui.UiNotifications;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.server.streams.DownloadHandler;
import com.vaadin.flow.server.streams.DownloadResponse;

import java.io.ByteArrayInputStream;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

public class ReportExportPanel extends VerticalLayout {
    private final Button pdf = new Button("Подготовить PDF");
    private final Button xlsx = new Button("Подготовить Excel (XLSX)");
    private final HorizontalLayout readyLinks = new HorizontalLayout();
    private final Map<ReportFormat, Anchor> links = new EnumMap<>(ReportFormat.class);
    private final Function<ReportFormat, ExportedReport> fetchReport;
    private final UiNotifications notifications;

    public ReportExportPanel(Function<ReportFormat, ExportedReport> fetchReport, UiNotifications notifications) {
        this.fetchReport = Objects.requireNonNull(fetchReport);
        this.notifications = Objects.requireNonNull(notifications);
        setPadding(false);
        setSpacing(true);
        setWidthFull();

        pdf.addClickListener(event -> prepare(ReportFormat.PDF));
        xlsx.addClickListener(event -> prepare(ReportFormat.XLSX));
        HorizontalLayout buttons = new HorizontalLayout(pdf, xlsx);
        buttons.setWrap(true);
        buttons.setAlignItems(FlexComponent.Alignment.CENTER);
        readyLinks.setWrap(true);
        add(new Paragraph("Сначала сформируйте отчёт. Затем подготовьте файл и нажмите появившуюся ссылку для скачивания."),
                buttons, readyLinks);
        setReady(false);
    }

    public void setReady(boolean enabled) {
        pdf.setEnabled(enabled);
        xlsx.setEnabled(enabled);
        clear();
    }

    public void clear() {
        links.clear();
        readyLinks.removeAll();
    }

    private void prepare(ReportFormat format) {
        try {
            ExportedReport result = fetchReport.apply(format);
            if (result == null || result.content() == null || result.content().length == 0) {
                throw new IllegalStateException("API вернул пустой файл отчёта.");
            }
            // The file is captured during the authenticated UI button request, not during a download request.
            byte[] bytes = Arrays.copyOf(result.content(), result.content().length);
            String filename = safeFilename(result.filename(), format);
            String mime = result.mediaType().toString();
            Anchor link = new Anchor(DownloadHandler.fromInputStream(event ->
                    new DownloadResponse(new ByteArrayInputStream(bytes), filename, mime, bytes.length),
                    filename), "Скачать " + format.name() + " — " + filename);
            link.getElement().setAttribute("download", filename);
            links.put(format, link);
            readyLinks.removeAll();
            readyLinks.add(links.values().toArray(Anchor[]::new));
            notifications.success("Файл " + format.name() + " подготовлен. Нажмите «Скачать».");
        } catch (RuntimeException error) {
            notifications.error(error);
        }
    }

    static String safeFilename(String filename, ReportFormat format) {
        String fallback = "report." + format.name().toLowerCase(java.util.Locale.ROOT);
        if (filename == null || filename.isBlank()) return fallback;
        String name = filename.replace('\\', '/');
        name = name.substring(name.lastIndexOf('/') + 1);
        name = name.replaceAll("[^A-Za-zА-Яа-яЁё0-9._-]", "_");
        if (name.isBlank() || name.equals(".") || name.equals("..")) return fallback;
        return name;
    }
}
