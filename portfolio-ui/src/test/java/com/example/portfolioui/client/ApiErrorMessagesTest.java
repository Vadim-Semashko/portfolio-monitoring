package com.example.portfolioui.client;

import com.example.portfolioui.dto.common.ApiErrorResponse;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.ResourceAccessException;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ApiErrorMessagesTest {

    @Test
    void validationErrorIsShownWithoutTechnicalDetails() {
        ApiErrorResponse problem = new ApiErrorResponse(
                "about:blank", "Bad Request", 400, "Некорректный запрос", "/api/projects", "VALIDATION_ERROR",
                List.of(new ApiErrorResponse.ValidationError("startDate", "Дата начала обязательна"))
        );
        assertEquals("Проверьте введённые данные: Дата начала обязательна",
                ApiErrorMessages.messageForStatus(400, problem));
    }

    @Test
    void conflictShowsSafeDomainMessage() {
        ApiErrorResponse problem = new ApiErrorResponse(
                "about:blank", "Conflict", 409, "Проект отменён", "/api/projects/5", "PROJECT_CANCELLED",
                List.of()
        );
        assertEquals("Проект отменён", ApiErrorMessages.messageForStatus(409, problem));
    }

    @Test
    void forbiddenDoesNotLeakBackendDetails() {
        assertEquals("У вас нет прав для выполнения этой операции.",
                ApiErrorMessages.messageForStatus(403, null));
    }

    @Test
    void connectionFailureHasActionableMessage() {
        assertEquals("Не удалось связаться с API. Проверьте, запущен ли сервер.",
                ApiErrorMessages.userMessage(new ResourceAccessException("Connection refused")));
    }
}
