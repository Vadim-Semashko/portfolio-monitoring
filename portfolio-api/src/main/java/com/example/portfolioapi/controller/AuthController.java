package com.example.portfolioapi.controller;

import com.example.portfolioapi.dto.auth.CurrentUserResponse;
import com.example.portfolioapi.dto.auth.TokenResponse;
import com.example.portfolioapi.dto.user.UserRole;
import com.example.portfolioapi.security.TokenService;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final TokenService tokenService;

    public AuthController(TokenService tokenService) {
        this.tokenService = tokenService;
    }

    @GetMapping("/me")
    public CurrentUserResponse getCurrentUser(Authentication authentication) {
        List<UserRole> roles = authentication.getAuthorities()
                .stream()
                .map(GrantedAuthority::getAuthority)
                .filter(authority -> authority.startsWith("ROLE_"))
                .map(authority -> UserRole.valueOf(authority.substring("ROLE_".length())))
                .toList();

        return new CurrentUserResponse(authentication.getName(), roles);
    }

    @PostMapping("/token")
    public TokenResponse issueToken(Authentication authentication) {
        if (!(authentication instanceof UsernamePasswordAuthenticationToken)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Для получения токена требуется Basic Authentication"
            );
        }

        return tokenService.generateToken(authentication.getName());
    }
}
