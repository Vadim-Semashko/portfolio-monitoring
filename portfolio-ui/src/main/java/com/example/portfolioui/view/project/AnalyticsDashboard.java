package com.example.portfolioui.view.project;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Span;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

public final class AnalyticsDashboard {
    private AnalyticsDashboard() { }

    public static Div section(String title, Component... content) {
        Div block = new Div();
        block.addClassName("analytics-section");
        block.getStyle().set("box-sizing", "border-box").set("width", "100%")
                .set("min-width", "0").set("padding", "var(--lumo-space-m, 1rem)")
                .set("border", "1px solid var(--lumo-contrast-10pct, #e2e8f0)")
                .set("border-radius", "var(--lumo-border-radius-l, 10px)")
                .set("background", "var(--lumo-base-color, #fff)")
                .set("display", "flex").set("flex-direction", "column").set("gap", "0.8rem");
        H3 heading = new H3(title);
        heading.getStyle().set("margin", "0");
        block.add(heading);
        block.add(content);
        return block;
    }

    public static Div grid(String minWidth, Component... components) {
        Div grid = new Div(components);
        grid.getStyle().set("display", "grid").set("gap", "0.75rem")
                .set("width", "100%")
                .set("grid-template-columns", "repeat(auto-fit, minmax(min(100%, " + minWidth + "), 1fr))");
        return grid;
    }

    public static Div metric(String title, String value, String hint, String assessment, String color) {
        Span label = new Span(title);
        label.getStyle().set("font-weight", "600");
        Span number = new Span(value);
        number.getStyle().set("font-size", "1.5rem").set("font-weight", "700")
                .set("font-variant-numeric", "tabular-nums").set("overflow-wrap", "anywhere");
        if (color != null) number.getStyle().set("color", color);
        Div card = new Div(label, number, muted(hint));
        card.addClassName("analytics-metric");
        card.getStyle().set("min-width", "0").set("display", "flex").set("flex-direction", "column")
                .set("gap", "0.4rem").set("padding", "0.9rem")
                .set("background", "var(--lumo-contrast-5pct, #f4f6f9)")
                .set("border-radius", "var(--lumo-border-radius-m, 8px)");
        if (assessment != null && !assessment.isBlank()) {
            Span status = new Span(assessment);
            status.getStyle().set("font-size", "0.85rem").set("font-weight", "600");
            if (color != null) status.getStyle().set("color", color);
            card.add(status);
        }
        return card;
    }

    public static Span muted(String text) {
        Span span = new Span(text);
        span.getStyle().set("font-size", "var(--lumo-font-size-s, 0.875rem)")
                .set("color", "var(--lumo-secondary-text-color, #64748b)");
        return span;
    }

    public static String deviationColor(BigDecimal value) {
        if (value == null || value.signum() == 0) return null;
        return value.signum() > 0 ? "var(--lumo-success-text-color, #15803d)"
                : "var(--lumo-error-text-color, #b91c1c)";
    }

    public static String barColor(BigDecimal value) {
        return value == null || value.signum() == 0 ? AnalyticsChartSvg.NEUTRAL
                : value.signum() > 0 ? AnalyticsChartSvg.POSITIVE : AnalyticsChartSvg.NEGATIVE;
    }

    public static Div chart(String svg, String alt) {
        return chart(svg, alt, "300px");
    }

    public static Div chart(String svg, String alt, String minWidth) {
        String uri = "data:image/svg+xml;base64," + Base64.getEncoder()
                .encodeToString(svg.getBytes(StandardCharsets.UTF_8));
        Image image = new Image(uri, alt);
        image.getStyle().set("width", "100%").set("min-width", minWidth)
                .set("height", "auto").set("display", "block");
        Div wrapper = new Div(image);
        wrapper.getStyle().set("width", "100%").set("overflow-x", "auto");
        return wrapper;
    }
}
