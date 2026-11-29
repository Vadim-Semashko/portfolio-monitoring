package com.example.portfolioapi.service;

import com.example.portfolioapi.dto.common.PageResponse;
import com.example.portfolioapi.dto.portfolio.PortfolioResponse;
import com.example.portfolioapi.dto.user.UserRole;
import com.example.portfolioapi.entity.Portfolio;
import com.example.portfolioapi.entity.Role;
import com.example.portfolioapi.entity.User;
import com.example.portfolioapi.repository.PortfolioRepository;
import com.example.portfolioapi.repository.UserRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PortfolioServiceTest {

    @Mock
    private PortfolioRepository portfolioRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private EntityManager entityManager;

    private PortfolioService portfolioService;

    @BeforeEach
    void setUp() {
        portfolioService = new PortfolioService(portfolioRepository, userRepository, entityManager);
    }

    @Test
    void shouldReturnOnlyCurrentManagersPortfoliosAsPageAndIncludeCreatedAt() {
        User manager = user(10L, UserRole.PORTFOLIO_MANAGER);
        when(userRepository.findByUsername("manager")).thenReturn(Optional.of(manager));

        Portfolio portfolio = new Portfolio(manager, "ERP", "ERP portfolio");
        ReflectionTestUtils.setField(portfolio, "id", 5L);
        OffsetDateTime createdAt = OffsetDateTime.parse("2026-11-29T10:15:00+03:00");
        ReflectionTestUtils.setField(portfolio, "createdAt", createdAt);

        when(portfolioRepository.findByManagerIdAndNameContainingIgnoreCase(
                eq(10L), eq("erp"), any()
        )).thenReturn(new PageImpl<>(List.of(portfolio), PageRequest.of(0, 20), 1));

        PageResponse<PortfolioResponse> response =
                portfolioService.getPortfolios("manager", " ERP ", 0, 20, null);

        assertEquals(1, response.totalElements());
        assertEquals(1, response.content().size());
        assertEquals(5L, response.content().getFirst().id());
        assertEquals(10L, response.content().getFirst().managerId());
        assertEquals(createdAt, response.content().getFirst().createdAt());
    }

    @Test
    void shouldDenyAdministratorPortfolioListAccess() {
        User admin = user(1L, UserRole.ADMIN);
        when(userRepository.findByUsername("admin")).thenReturn(Optional.of(admin));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> portfolioService.getPortfolios("admin", null, 0, 20, null)
        );

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());
        verify(portfolioRepository, never()).findByManagerIdAndNameContainingIgnoreCase(
                any(), any(), any()
        );
    }

    @Test
    void shouldHideAnotherManagersPortfolio() {
        User currentManager = user(10L, UserRole.PORTFOLIO_MANAGER);
        User anotherManager = user(11L, UserRole.PORTFOLIO_MANAGER);
        when(userRepository.findByUsername("manager")).thenReturn(Optional.of(currentManager));

        Portfolio portfolio = new Portfolio(anotherManager, "Private", null);
        when(portfolioRepository.findById(99L)).thenReturn(Optional.of(portfolio));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> portfolioService.getPortfolio(99L, "manager")
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }

    private User user(Long id, UserRole role) {
        User user = new User(
                new Role(role.name(), role.name()),
                "user" + id,
                "password-hash",
                "Test User " + id,
                "user" + id + "@example.com"
        );
        ReflectionTestUtils.setField(user, "id", id);
        return user;
    }
}
