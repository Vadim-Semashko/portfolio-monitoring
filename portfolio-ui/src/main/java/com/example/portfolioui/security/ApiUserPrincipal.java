package com.example.portfolioui.security;

import org.springframework.security.core.GrantedAuthority;

import java.io.Serializable;
import java.security.Principal;
import java.util.List;

public record ApiUserPrincipal(
        String username,
        String accessToken,
        List<GrantedAuthority> authorities
) implements Principal, Serializable {

    public ApiUserPrincipal {
        authorities = List.copyOf(authorities);
    }

    @Override
    public String getName() {
        return username;
    }

    @Override
    public String toString() {
        return "ApiUserPrincipal[username=" + username + "]";
    }
}
