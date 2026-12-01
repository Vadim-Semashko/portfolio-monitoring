package com.example.portfolioui.client.query;

import org.springframework.web.util.UriBuilder;

public final class ApiQuery {
    private ApiQuery() {
    }

    public static void add(UriBuilder builder, String name, Object value) {
        if (value != null && (!(value instanceof String text) || !text.isBlank())) {
            builder.queryParam(name, value);
        }
    }

    public static void page(UriBuilder builder, PageQuery params) {
        PageQuery page = params == null ? PageQuery.defaults() : params;
        builder.queryParam("page", page.page());
        builder.queryParam("size", page.size());
        for (String order : page.sort()) {
            builder.queryParam("sort", order);
        }
    }

    public static void range(UriBuilder builder, DateRange range) {
        if (range != null) {
            add(builder, "fromDate", range.fromDate());
            add(builder, "toDate", range.toDate());
        }
    }

    public static void report(UriBuilder builder, ReportSelection selection) {
        add(builder, "reportDate", selection.reportDate());
        add(builder, "fromDate", selection.fromDate());
        add(builder, "toDate", selection.toDate());
    }
}
