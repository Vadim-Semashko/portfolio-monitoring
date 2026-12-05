package com.example.portfolioui.view.report;

import com.example.portfolioui.client.query.ReportSelection;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;

import java.time.LocalDate;

public class ReportCriteriaPanel extends VerticalLayout {
    private final ComboBox<ReportMode> mode = new ComboBox<>("Период отчёта");
    private final DatePicker reportDate = new DatePicker("Отчётная дата");
    private final DatePicker fromDate = new DatePicker("Начало периода");
    private final DatePicker toDate = new DatePicker("Конец периода");
    private final Span validation = new Span();
    private Runnable onChange = () -> { };

    public ReportCriteriaPanel() {
        setPadding(false);
        setSpacing(false);
        setWidthFull();

        LocalDate today = LocalDate.now();
        mode.setItems(ReportMode.values());
        mode.setItemLabelGenerator(ReportMode::label);
        mode.setValue(ReportMode.ON_DATE);
        mode.setWidth("220px");

        reportDate.setValue(today);
        fromDate.setValue(today.withDayOfMonth(1));
        toDate.setValue(today);
        reportDate.setMax(today);
        fromDate.setMax(today);
        toDate.setMax(today);
        reportDate.setWidth("185px");
        fromDate.setWidth("185px");
        toDate.setWidth("185px");

        validation.getStyle().set("color", "var(--lumo-error-text-color)");
        validation.setVisible(false);
        HorizontalLayout row = new HorizontalLayout(mode, reportDate, fromDate, toDate);
        row.setAlignItems(FlexComponent.Alignment.END);
        row.setWrap(true);
        row.setWidthFull();
        add(row, validation);
        updateVisibility();

        mode.addValueChangeListener(event -> {
            updateVisibility();
            changed();
        });
        reportDate.addValueChangeListener(event -> changed());
        fromDate.addValueChangeListener(event -> changed());
        toDate.addValueChangeListener(event -> changed());
    }

    public void onChange(Runnable listener) {
        onChange = listener == null ? () -> { } : listener;
    }

    public ReportSelection selection() {
        try {
            ReportSelection result = ReportCriteriaValidator.validate(
                    mode.getValue(), reportDate.getValue(),
                    fromDate.getValue(), toDate.getValue(), LocalDate.now());
            validation.setVisible(false);
            return result;
        } catch (IllegalArgumentException exception) {
            validation.setText(exception.getMessage());
            validation.setVisible(true);
            return null;
        }
    }

    private void changed() {
        validation.setVisible(false);
        onChange.run();
    }

    private void updateVisibility() {
        boolean single = mode.getValue() != ReportMode.PERIOD;
        reportDate.setVisible(single);
        fromDate.setVisible(!single);
        toDate.setVisible(!single);
    }
}
