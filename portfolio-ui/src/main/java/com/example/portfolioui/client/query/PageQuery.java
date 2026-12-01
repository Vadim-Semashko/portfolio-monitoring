package com.example.portfolioui.client.query;

import java.util.List;

public record PageQuery(int page, int size, List<String> sort) {
    public PageQuery {
        if (page < 0) {
            throw new IllegalArgumentException("Номер страницы не может быть отрицательным");
        }
        if (size < 1 || size > 100) {
            throw new IllegalArgumentException("Размер страницы должен быть в диапазоне от 1 до 100");
        }
        sort = sort == null ? List.of() : List.copyOf(sort);
    }

    public static PageQuery defaults() {
        return new PageQuery(0, 20, List.of());
    }

    public static PageQuery of(int page, int size, String... sort) {
        return new PageQuery(page, size, List.of(sort));
    }
}
