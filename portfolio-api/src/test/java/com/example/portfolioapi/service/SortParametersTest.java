package com.example.portfolioapi.service;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SortParametersTest {

    @Test
    void acceptsUnsplitSortParameter() {
        assertEquals(List.of("username,asc"),
                SortParameters.normalize(List.of("username,asc")));
    }

    @Test
    void acceptsSpringMvcCommaSplitSortParameter() {
        assertEquals(List.of("username,asc"),
                SortParameters.normalize(List.of("username", "asc")));
    }

    @Test
    void acceptsSeveralSortParametersRegardlessOfRepresentation() {
        assertEquals(List.of("username,asc", "id,desc", "active,asc"),
                SortParameters.normalize(List.of(
                        "username", "asc", "id,desc", "active", "asc"
                )));
    }

    @Test
    void handlesCaseInsensitiveDirection() {
        assertEquals(List.of("name,DESC"),
                SortParameters.normalize(List.of("name", "DESC")));
    }

    @Test
    void acceptsMissingSortAsDefault() {
        assertEquals(List.of(), SortParameters.normalize(null));
        assertEquals(List.of(), SortParameters.normalize(List.of()));
    }

    @Test
    void rejectsIncompleteSort() {
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> SortParameters.normalize(List.of("username"))
        );
        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
    }

    @Test
    void rejectsOrphanedDirection() {
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> SortParameters.normalize(List.of("username,asc", "desc"))
        );
        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
    }
}
