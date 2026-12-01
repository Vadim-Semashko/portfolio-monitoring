package com.example.portfolioui.client;

import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriBuilder;

import java.net.URI;
import java.util.function.Consumer;

@Component
public class ApiRequest {

    private final RestClient client;

    public ApiRequest(RestClient portfolioRestClient) {
        this.client = portfolioRestClient;
    }

    public <T> T get(String path, Class<T> type, Consumer<UriBuilder> query, Object... pathVariables) {
        return requireBody(client.get()
                .uri(uri -> uri(uri, path, query, pathVariables))
                .accept(MediaType.APPLICATION_JSON)
                .retrieve().body(type), path);
    }

    public <T> T get(String path, ParameterizedTypeReference<T> type,
                     Consumer<UriBuilder> query, Object... pathVariables) {
        return requireBody(client.get()
                .uri(uri -> uri(uri, path, query, pathVariables))
                .accept(MediaType.APPLICATION_JSON)
                .retrieve().body(type), path);
    }

    public <T> T post(String path, Object body, Class<T> type, Object... pathVariables) {
        return send(HttpMethod.POST, path, body, type, null, pathVariables);
    }

    public <T> T postWithoutBody(String path, Class<T> type,
                                 Consumer<UriBuilder> query, Object... pathVariables) {
        return send(HttpMethod.POST, path, null, type, query, pathVariables);
    }

    public <T> T put(String path, Object body, Class<T> type, Object... pathVariables) {
        return send(HttpMethod.PUT, path, body, type, null, pathVariables);
    }

    public <T> T patch(String path, Object body, Class<T> type, Object... pathVariables) {
        return send(HttpMethod.PATCH, path, body, type, null, pathVariables);
    }

    public ResponseEntity<byte[]> download(String path, MediaType mediaType,
                                            Consumer<UriBuilder> query, Object... pathVariables) {
        return client.get()
                .uri(uri -> uri(uri, path, query, pathVariables))
                .accept(mediaType)
                .retrieve().toEntity(byte[].class);
    }

    private <T> T send(HttpMethod method, String path, Object body,
                       Class<T> type, Consumer<UriBuilder> query, Object... variables) {
        RestClient.RequestBodySpec request = client.method(method)
                .uri(uri -> uri(uri, path, query, variables))
                .accept(MediaType.APPLICATION_JSON);
        if (body != null) {
            request.contentType(MediaType.APPLICATION_JSON).body(body);
        }
        return requireBody(request.retrieve().body(type), path);
    }

    private URI uri(UriBuilder builder, String path,
                    Consumer<UriBuilder> query, Object[] variables) {
        builder.path(path);
        if (query != null) {
            query.accept(builder);
        }
        return builder.build(variables);
    }

    private static <T> T requireBody(T response, String path) {
        if (response == null) {
            throw new IllegalStateException("API вернул пустой ответ: " + path);
        }
        return response;
    }
}
