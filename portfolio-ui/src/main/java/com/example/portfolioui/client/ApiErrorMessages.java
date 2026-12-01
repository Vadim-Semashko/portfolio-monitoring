package com.example.portfolioui.client;

import com.example.portfolioui.dto.common.ApiErrorResponse;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

public final class ApiErrorMessages {

    private ApiErrorMessages() {
    }

    public static String userMessage(Throwable exception) {
        if (exception instanceof RestClientResponseException response) {
            ApiErrorResponse problem = null;
            try {
                problem = response.getResponseBodyAs(ApiErrorResponse.class);
            } catch (RuntimeException ignored) {
            }
            return messageForStatus(response.getStatusCode().value(), problem);
        }
        if (exception instanceof ResourceAccessException) {
            return "Не удалось связаться с API. Проверьте, запущен ли сервер.";
        }
        if (exception instanceof RestClientException) {
            return "Ошибка обмена данными с API.";
        }
        return "Не удалось выполнить операцию.";
    }

    static String messageForStatus(int status, ApiErrorResponse problem) {
        String detail = problem == null ? null : problem.detail();
        if (status == 400) {
            if (problem != null && problem.errors() != null && !problem.errors().isEmpty()) {
                ApiErrorResponse.ValidationError first = problem.errors().getFirst();
                if (first != null && hasText(first.message())) {
                    return "Проверьте введённые данные: " + first.message().trim();
                }
            }
            return hasText(detail) ? detail.trim() : "Проверьте корректность введённых данных.";
        }
        if (status == 401) {
            return "Срок действия авторизации истёк. Войдите повторно.";
        }
        if (status == 403) {
            return "У вас нет прав для выполнения этой операции.";
        }
        if (status == 404) {
            return "Запрошенные данные не найдены или недоступны.";
        }
        if (status == 409) {
            return hasText(detail) ? detail.trim() : "Операция конфликтует с текущим состоянием данных.";
        }
        if (status >= 500) {
            return "Внутренняя ошибка сервера API. Повторите попытку позднее.";
        }
        return "API вернул ошибку (HTTP " + status + ").";
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
