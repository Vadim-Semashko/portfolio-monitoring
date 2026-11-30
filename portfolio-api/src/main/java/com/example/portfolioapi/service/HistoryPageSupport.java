package com.example.portfolioapi.service;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

final class HistoryPageSupport {
    private HistoryPageSupport() { }

    static void validateDates(LocalDate from, LocalDate to) {
        if ((from == null) != (to == null)) {
            throw badRequest("fromDate и toDate необходимо передавать вместе");
        }
        if (from != null && from.isAfter(to)) {
            throw badRequest("Начало периода не может быть позже окончания");
        }
    }

    static Pageable pageable(
            int page,
            int size,
            List<String> requestedSort,
            String defaultDateField,
            Set<String> allowedFields
    ) {
        return pageable(page, size, requestedSort, defaultDateField, allowedFields, Sort.Direction.ASC);
    }

    static Pageable pageable(
            int page,
            int size,
            List<String> requestedSort,
            String defaultDateField,
            Set<String> allowedFields,
            Sort.Direction defaultDirection
    ) {
        if (page < 0 || size < 1 || size > 100) {
            throw badRequest("page должен быть >= 0, size — от 1 до 100");
        }
        if (requestedSort == null || requestedSort.isEmpty()) {
            return PageRequest.of(page, size,
                    Sort.by(new Sort.Order(defaultDirection, defaultDateField), Sort.Order.asc("id")));
        }

        List<String> normalized = new ArrayList<>();
        for (int i = 0; i < requestedSort.size(); i++) {
            String value = requestedSort.get(i);
            if (value == null || value.isBlank()) {
                throw badRequest("Некорректный параметр сортировки");
            }
            if (value.contains(",")) {
                normalized.add(value);
            } else if (i + 1 < requestedSort.size()
                    && ("asc".equalsIgnoreCase(requestedSort.get(i + 1))
                    || "desc".equalsIgnoreCase(requestedSort.get(i + 1)))) {
                normalized.add(value + "," + requestedSort.get(++i));
            } else {
                throw badRequest("Сортировка должна иметь формат field,asc или field,desc");
            }
        }

        List<Sort.Order> orders = new ArrayList<>();
        for (String parameter : normalized) {
            String[] parts = parameter.split(",", -1);
            if (parts.length != 2 || !allowedFields.contains(parts[0].trim())) {
                throw badRequest("Недопустимое поле сортировки");
            }
            String direction = parts[1].trim();
            if (!"asc".equalsIgnoreCase(direction) && !"desc".equalsIgnoreCase(direction)) {
                throw badRequest("Направление сортировки должно быть asc или desc");
            }
            orders.add(new Sort.Order(Sort.Direction.fromString(direction), parts[0].trim()));
        }
        if (orders.stream().noneMatch(order -> "id".equals(order.getProperty()))) {
            orders.add(Sort.Order.asc("id"));
        }
        return PageRequest.of(page, size, Sort.by(orders));
    }

    private static ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
