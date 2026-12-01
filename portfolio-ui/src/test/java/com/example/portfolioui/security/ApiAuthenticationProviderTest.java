package com.example.portfolioui.security;

import com.example.portfolioui.client.AuthApiClient;
import com.example.portfolioui.dto.auth.CurrentUserResponse;
import com.example.portfolioui.dto.auth.TokenResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ApiAuthenticationProviderTest {

    @Mock
    private AuthApiClient authApiClient;
    @InjectMocks
    private ApiAuthenticationProvider provider;

    @Test
    void authenticatedNameIsUsernameAndOnlyAppRolesAreGranted() {
        when(authApiClient.login("portfolio-manager", "secret"))
                .thenReturn(new TokenResponse("test-jwt", "Bearer", 3600));
        when(authApiClient.getCurrentUser("test-jwt"))
                .thenReturn(new CurrentUserResponse(
                        "portfolio-manager", List.of("PORTFOLIO_MANAGER", "FACTOR_PASSWORD")
                ));

        Authentication authentication = provider.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated("portfolio-manager", "secret")
        );

        assertTrue(authentication.isAuthenticated());
        assertEquals("portfolio-manager", authentication.getName());
        assertTrue(authentication.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_PORTFOLIO_MANAGER".equals(authority.getAuthority())));
        assertFalse(authentication.getAuthorities().stream()
                .anyMatch(authority -> "FACTOR_PASSWORD".equals(authority.getAuthority())));
        assertFalse(authentication.getPrincipal().toString().contains("test-jwt"));
    }
}
