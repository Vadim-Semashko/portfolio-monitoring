package com.example.portfolioui.security;

import com.example.portfolioui.config.ApiBearerTokenInterceptor;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.io.IOException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ApiBearerTokenInterceptorTest {

    private final ApiBearerTokenInterceptor interceptor = new ApiBearerTokenInterceptor();

    @AfterEach
    void resetSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void addsBearerTokenFromAuthenticatedPrincipal() throws IOException {
        ApiUserPrincipal principal = new ApiUserPrincipal(
                "pm", "test-jwt", List.of(new SimpleGrantedAuthority("ROLE_PORTFOLIO_MANAGER"))
        );
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(principal, null, principal.authorities())
        );
        HttpHeaders headers = callInterceptor(new HttpHeaders());
        assertEquals("Bearer test-jwt", headers.getFirst(HttpHeaders.AUTHORIZATION));
    }

    @Test
    void preservesExplicitBasicAuthorizationHeader() throws IOException {
        ApiUserPrincipal principal = new ApiUserPrincipal(
                "pm", "test-jwt", List.of(new SimpleGrantedAuthority("ROLE_PORTFOLIO_MANAGER"))
        );
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(principal, null, principal.authorities())
        );
        HttpHeaders initial = new HttpHeaders();
        initial.setBasicAuth("login", "password");
        HttpHeaders headers = callInterceptor(initial);
        assertEquals(initial.getFirst(HttpHeaders.AUTHORIZATION), headers.getFirst(HttpHeaders.AUTHORIZATION));
    }

    @Test
    void anonymousRequestDoesNotReceiveBearerToken() throws IOException {
        HttpHeaders headers = callInterceptor(new HttpHeaders());
        assertNull(headers.getFirst(HttpHeaders.AUTHORIZATION));
    }

    private HttpHeaders callInterceptor(HttpHeaders headers) throws IOException {
        HttpRequest request = mock(HttpRequest.class);
        ClientHttpRequestExecution execution = mock(ClientHttpRequestExecution.class);
        when(request.getHeaders()).thenReturn(headers);
        when(execution.execute(eq(request), any(byte[].class))).thenReturn(mock(ClientHttpResponse.class));
        interceptor.intercept(request, new byte[0], execution);
        return headers;
    }
}
