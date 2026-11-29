package com.example.portfolioapi.service;

import com.example.portfolioapi.dto.user.UserRole;
import com.example.portfolioapi.entity.Portfolio;
import com.example.portfolioapi.entity.Project;
import com.example.portfolioapi.entity.Role;
import com.example.portfolioapi.entity.User;
import com.example.portfolioapi.repository.ProjectRepository;
import com.example.portfolioapi.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProjectAccessServiceTest {

    @Mock
    private ProjectRepository projectRepository;
    @Mock
    private UserRepository userRepository;

    private ProjectAccessService accessService;

    @BeforeEach
    void setUp() {
        accessService = new ProjectAccessService(projectRepository, userRepository);
    }

    @Test
    void portfolioManagerCanViewButCannotManageProjectPlanOrActualData() {
        User portfolioManager = user(10L, UserRole.PORTFOLIO_MANAGER);
        User projectManager = user(12L, UserRole.PROJECT_MANAGER);
        Portfolio portfolio = new Portfolio(portfolioManager, "Portfolio", null);
        Project project = project(portfolio, projectManager);

        when(userRepository.findByUsername("portfolio-manager")).thenReturn(Optional.of(portfolioManager));
        when(projectRepository.findById(5L)).thenReturn(Optional.of(project));

        accessService.requireViewAccess(5L, "portfolio-manager");

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> accessService.requireManageAccess(5L, "portfolio-manager")
        );

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());
    }

    @Test
    void assignedProjectManagerCanManageProject() {
        User portfolioManager = user(10L, UserRole.PORTFOLIO_MANAGER);
        User projectManager = user(12L, UserRole.PROJECT_MANAGER);
        Portfolio portfolio = new Portfolio(portfolioManager, "Portfolio", null);
        Project project = project(portfolio, projectManager);

        when(userRepository.findByUsername("project-manager")).thenReturn(Optional.of(projectManager));
        when(projectRepository.findById(5L)).thenReturn(Optional.of(project));

        Project result = accessService.requireManageAccess(5L, "project-manager");

        org.junit.jupiter.api.Assertions.assertSame(project, result);
    }

    @Test
    void administratorCannotViewProjectEvenIfProjectExists() {
        User admin = user(1L, UserRole.ADMIN);
        when(userRepository.findByUsername("admin")).thenReturn(Optional.of(admin));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> accessService.requireViewAccess(5L, "admin")
        );

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());
    }

    private Project project(Portfolio portfolio, User manager) {
        Project project = new Project(
                portfolio,
                manager,
                "Project",
                null,
                LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 12, 31)
        );
        ReflectionTestUtils.setField(project, "id", 5L);
        return project;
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
