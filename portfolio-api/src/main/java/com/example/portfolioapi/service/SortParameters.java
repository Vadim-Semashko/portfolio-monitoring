package com.example.portfolioapi.service;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;

final class SortParameters {
    private SortParameters() {}

    static List<String> normalize(List<String> input) {
        if (input == null || input.isEmpty()) {
            return List.of();
        }

        List<String> normalized = new ArrayList<>();
        for (int index = 0; index < input.size(); index++) {
            String value = input.get(index);
            if (value == null || value.isBlank()) {
                throw invalidFormat();
            }

            if (value.contains(",")) {
                normalized.add(value);
            } else if (index + 1 < input.size()
                    && ("asc".equalsIgnoreCase(input.get(index + 1))
                    || "desc".equalsIgnoreCase(input.get(index + 1)))) {
                normalized.add(value + "," + input.get(++index));
            } else {
                throw invalidFormat();
            }
        }
        return List.copyOf(normalized);
    }

    private static ResponseStatusException invalidFormat() {
        return new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Сортировка должна иметь формат field,asc или field,desc"
        );
    }
}
