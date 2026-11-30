package com.example.portfolioapi.service;

import org.springframework.http.MediaType;

public record ExportedReport(
        byte[] content,
        MediaType contentType,
        String filename
) {
}
