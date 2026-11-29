package com.example.portfolioapi.security;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
public class ApiSecurityExceptionHandler implements AuthenticationEntryPoint, AccessDeniedHandler {

    @Override
    public void commence(
            HttpServletRequest request,
            HttpServletResponse response,
            AuthenticationException authException
    ) throws IOException, ServletException {
        if (request.getRequestURI().equals("/api/auth/token")) {
            response.setHeader("WWW-Authenticate", "Basic realm=\"portfolio-api\"");
        } else {
            response.setHeader("WWW-Authenticate", "Bearer");
        }

        writeError(response, request, HttpStatus.UNAUTHORIZED,
                "Требуется аутентификация или переданы неверные учётные данные", "UNAUTHORIZED");
    }

    @Override
    public void handle(
            HttpServletRequest request,
            HttpServletResponse response,
            AccessDeniedException accessDeniedException
    ) throws IOException, ServletException {
        writeError(response, request, HttpStatus.FORBIDDEN,
                "Недостаточно полномочий для выполнения операции", "FORBIDDEN");
    }

    private void writeError(
            HttpServletResponse response,
            HttpServletRequest request,
            HttpStatus status,
            String detail,
            String code
    ) throws IOException {
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");

        String body = "{"
                + "\"type\":\"about:blank\","
                + "\"title\":\"" + escapeJson(status.getReasonPhrase()) + "\","
                + "\"status\":" + status.value() + ","
                + "\"detail\":\"" + escapeJson(detail) + "\","
                + "\"instance\":\"" + escapeJson(request.getRequestURI()) + "\","
                + "\"code\":\"" + escapeJson(code) + "\","
                + "\"errors\":[]"
                + "}";

        response.getWriter().write(body);
    }

    private String escapeJson(String value) {
        return value.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\r", "\\r")
                .replace("\n", "\\n")
                .replace("\t", "\\t");
    }
}
