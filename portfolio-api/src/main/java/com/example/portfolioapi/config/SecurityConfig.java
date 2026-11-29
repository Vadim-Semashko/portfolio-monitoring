package com.example.portfolioapi.config;

import com.example.portfolioapi.security.ApiSecurityExceptionHandler;
import com.example.portfolioapi.security.DatabaseJwtAuthenticationConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }

    @Bean
    @Order(1)
    public SecurityFilterChain tokenSecurityFilterChain(
            HttpSecurity http,
            ApiSecurityExceptionHandler securityExceptionHandler
    ) throws Exception {
        http
                .securityMatcher("/api/auth/token")
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth.anyRequest().authenticated())
                .httpBasic(basic -> basic.authenticationEntryPoint(securityExceptionHandler))
                .exceptionHandling(exceptions -> exceptions.accessDeniedHandler(securityExceptionHandler))
                .formLogin(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable);

        return http.build();
    }

    @Bean
    @Order(2)
    public SecurityFilterChain apiSecurityFilterChain(
            HttpSecurity http,
            DatabaseJwtAuthenticationConverter jwtConverter,
            ApiSecurityExceptionHandler securityExceptionHandler
    ) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.GET, "/api/health").permitAll()
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")
                        .requestMatchers("/api/auth/**").authenticated()
                        .requestMatchers(HttpMethod.GET, "/api/project-managers").hasRole("PORTFOLIO_MANAGER")
                        .requestMatchers("/api/portfolios/**").hasRole("PORTFOLIO_MANAGER")
                        .requestMatchers(HttpMethod.PATCH, "/api/projects/*/portfolio").hasRole("PORTFOLIO_MANAGER")
                        .requestMatchers(HttpMethod.POST, "/api/projects/*/cancel").hasRole("PORTFOLIO_MANAGER")
                        .requestMatchers(HttpMethod.GET, "/api/projects/*/plan").hasAnyRole("PORTFOLIO_MANAGER", "PROJECT_MANAGER")
                        .requestMatchers(HttpMethod.POST, "/api/projects/*/plan").hasRole("PROJECT_MANAGER")
                        .requestMatchers(HttpMethod.PUT, "/api/projects/*/plan").hasRole("PROJECT_MANAGER")
                        .requestMatchers(HttpMethod.GET, "/api/plans/*/tasks").hasAnyRole("PORTFOLIO_MANAGER", "PROJECT_MANAGER")
                        .requestMatchers(HttpMethod.POST, "/api/plans/*/tasks").hasRole("PROJECT_MANAGER")
                        .requestMatchers(HttpMethod.GET, "/api/tasks/*/progress").hasAnyRole("PORTFOLIO_MANAGER", "PROJECT_MANAGER")
                        .requestMatchers(HttpMethod.PUT, "/api/tasks/*/progress").hasRole("PROJECT_MANAGER")
                        .requestMatchers(HttpMethod.GET, "/api/tasks/*/costs").hasAnyRole("PORTFOLIO_MANAGER", "PROJECT_MANAGER")
                        .requestMatchers(HttpMethod.POST, "/api/tasks/*/costs").hasRole("PROJECT_MANAGER")
                        .requestMatchers(HttpMethod.PUT, "/api/tasks/*/costs/*").hasRole("PROJECT_MANAGER")
                        .requestMatchers(HttpMethod.PUT, "/api/tasks/*").hasRole("PROJECT_MANAGER")
                        .requestMatchers("/api/projects/**").hasAnyRole("PORTFOLIO_MANAGER", "PROJECT_MANAGER")
                        .requestMatchers("/api/plans/**").hasAnyRole("PORTFOLIO_MANAGER", "PROJECT_MANAGER")
                        .requestMatchers("/api/tasks/**").hasAnyRole("PORTFOLIO_MANAGER", "PROJECT_MANAGER")
                        .anyRequest().authenticated()
                )
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint(securityExceptionHandler)
                        .accessDeniedHandler(securityExceptionHandler)
                )
                .oauth2ResourceServer(oauth2 -> oauth2
                        .authenticationEntryPoint(securityExceptionHandler)
                        .accessDeniedHandler(securityExceptionHandler)
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtConverter))
                )
                .formLogin(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable);

        return http.build();
    }
}
