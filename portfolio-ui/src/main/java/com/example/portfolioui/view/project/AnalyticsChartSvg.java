package com.example.portfolioui.view.project;

import java.math.BigDecimal;
import java.math.MathContext;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;

final class AnalyticsChartSvg {
    static final String PLAN = "#2563eb", EARNED = "#0f766e", ACTUAL = "#b45309";
    static final String POSITIVE = "#15803d", NEGATIVE = "#b91c1c", NEUTRAL = "#64748b";
    record Bar(String label, BigDecimal value, String color) { }
    record Point(LocalDate date, BigDecimal pv, BigDecimal ev, BigDecimal ac) { }
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yy");

    private AnalyticsChartSvg() { }

    static String bars(List<Bar> bars) {
        int height = 34 + bars.size() * 49;
        StringBuilder svg = start(640, height);
        BigDecimal min = BigDecimal.ZERO, max = BigDecimal.ZERO;
        for (Bar bar : bars) {
            if (bar.value() != null) {
                min = min.min(bar.value());
                max = max.max(bar.value());
            }
        }
        if (min.compareTo(max) == 0) max = BigDecimal.ONE;
        double zero = 115 + 345 * fraction(BigDecimal.ZERO, min, max);
        line(svg, zero, 8, zero, height - 20, "#94a3b8", 1);
        for (int i = 0; i < bars.size(); i++) {
            Bar bar = bars.get(i);
            int y = 16 + i * 49;
            text(svg, 12, y + 19, bar.label(), "start", 13);
            if (bar.value() != null) {
                double end = 115 + 345 * fraction(bar.value(), min, max);
                svg.append("<rect x=\"").append(n(Math.min(zero, end)))
                        .append("\" y=\"").append(y).append("\" width=\"")
                        .append(n(Math.abs(end - zero))).append("\" height=\"26\" rx=\"3\" fill=\"")
                        .append(escape(bar.color())).append("\"/>");
                if (bar.value().signum() == 0) circle(svg, zero, y + 13, bar.color());
            }
            text(svg, 628, y + 19, bar.value() == null ? "Нет данных" : number(bar.value()), "end", 13);
        }
        return svg.append("</svg>").toString();
    }

    static String trend(List<Point> source) {
        List<Point> points = source.stream().filter(p -> p.date() != null)
                .sorted(Comparator.comparing(Point::date)).toList();
        StringBuilder svg = start(760, 300);
        if (points.isEmpty()) return svg.append("</svg>").toString();
        BigDecimal min = BigDecimal.ZERO, max = BigDecimal.ZERO;
        for (Point p : points) {
            for (BigDecimal v : new BigDecimal[]{p.pv(), p.ev(), p.ac()}) {
                if (v != null) { min = min.min(v); max = max.max(v); }
            }
        }
        if (min.compareTo(max) == 0) max = BigDecimal.ONE;
        long span = ChronoUnit.DAYS.between(points.getFirst().date(), points.getLast().date());
        for (int i = 0; i <= 4; i++) {
            double y = 18 + i * 54;
            BigDecimal tick = max.subtract(max.subtract(min).multiply(BigDecimal.valueOf(i)).divide(BigDecimal.valueOf(4)));
            line(svg, 96, y, 738, y, "#e2e8f0", 1);
            text(svg, 86, y + 4, number(tick), "end", 11);
        }
        line(svg, 96, 234, 738, 234, "#94a3b8", 1);
        int ticks = (int) Math.min(5, span + 1);
        for (int i = 0; i < ticks; i++) {
            long offset = ticks == 1 ? 0 : Math.round((double) span * i / (ticks - 1));
            double x = span == 0 ? 417 : 96 + 642.0 * offset / span;
            text(svg, x, 254, DATE.format(points.getFirst().date().plusDays(offset)), "middle", 11);
        }
        series(svg, points, Point::pv, PLAN, min, max, span);
        series(svg, points, Point::ev, EARNED, min, max, span);
        series(svg, points, Point::ac, ACTUAL, min, max, span);
        legend(svg, 112, "PV — план", PLAN);
        legend(svg, 325, "EV — освоено", EARNED);
        legend(svg, 548, "AC — затраты", ACTUAL);
        return svg.append("</svg>").toString();
    }

    private static void series(StringBuilder svg, List<Point> points, Function<Point, BigDecimal> getter,
                               String color, BigDecimal min, BigDecimal max, long span) {
        double lastX = 0, lastY = 0;
        boolean connected = false;
        for (Point p : points) {
            BigDecimal value = getter.apply(p);
            if (value == null) { connected = false; continue; }
            double x = span == 0 ? 417 : 96 + 642.0 * ChronoUnit.DAYS.between(points.getFirst().date(), p.date()) / span;
            double y = 234 - 216 * fraction(value, min, max);
            if (connected) line(svg, lastX, lastY, x, y, color, 2.3);
            circle(svg, x, y, color);
            lastX = x; lastY = y; connected = true;
        }
    }

    private static double fraction(BigDecimal value, BigDecimal min, BigDecimal max) {
        return value.subtract(min).divide(max.subtract(min), MathContext.DECIMAL64).doubleValue();
    }
    private static String number(BigDecimal value) {
        BigDecimal v = value.stripTrailingZeros();
        String plain = v.toPlainString();
        if (plain.length() > 15) plain = v.round(new MathContext(5)).toEngineeringString();
        return plain.replace('.', ',');
    }
    private static StringBuilder start(int width, int height) {
        return new StringBuilder("<svg xmlns=\"http://www.w3.org/2000/svg\" viewBox=\"0 0 ")
                .append(width).append(' ').append(height).append("\" font-family=\"Arial,sans-serif\">")
                .append("<rect width=\"100%\" height=\"100%\" rx=\"8\" fill=\"#ffffff\"/>");
    }
    private static void text(StringBuilder svg, double x, double y, String value, String anchor, int size) {
        svg.append("<text x=\"").append(n(x)).append("\" y=\"").append(n(y))
                .append("\" text-anchor=\"").append(anchor).append("\" font-size=\"").append(size)
                .append("\" fill=\"#334155\">").append(escape(value)).append("</text>");
    }
    private static void line(StringBuilder svg, double x1, double y1, double x2, double y2, String color, double width) {
        svg.append("<line x1=\"").append(n(x1)).append("\" y1=\"").append(n(y1))
                .append("\" x2=\"").append(n(x2)).append("\" y2=\"").append(n(y2))
                .append("\" stroke=\"").append(escape(color)).append("\" stroke-width=\"").append(n(width)).append("\"/>");
    }
    private static void circle(StringBuilder svg, double x, double y, String color) {
        svg.append("<circle cx=\"").append(n(x)).append("\" cy=\"").append(n(y))
                .append("\" r=\"3\" fill=\"").append(escape(color)).append("\"/>");
    }
    private static void legend(StringBuilder svg, int x, String label, String color) {
        line(svg, x, 280, x + 20, 280, color, 3);
        text(svg, x + 27, 284, label, "start", 12);
    }
    private static String n(double value) { return String.format(Locale.ROOT, "%.2f", value); }
    private static String escape(String value) {
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&apos;");
    }
}
