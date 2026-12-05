package com.example.portfolioui.view.report;

public enum ReportMode {
    ON_DATE("На отчётную дату"),
    PERIOD("За период");

    private final String label;

    ReportMode(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
