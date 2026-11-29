package com.example.portfolioapi.service;

import com.example.portfolioapi.dto.common.PageResponse;
import com.example.portfolioapi.dto.project.ProjectResponse;
import com.example.portfolioapi.dto.user.UserRole;
import com.example.portfolioapi.entity.Portfolio;
import com.example.portfolioapi.entity.Project;
import com.example.portfolioapi.entity.ProjectStatus;
import com.example.portfolioapi.entity.Role;
import com.example.portfolioapi.entity.User;
import com.example.portfolioapi.repository.PortfolioRepository;
import com.example.portfolioapi.repository.ProjectRepository;
import com.example.portfolioapi.repository.UserRepository;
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

import java.time.LocalDate;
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
class ProjectServicePortfolioAccessTest {

    @Mock
    private ProjectRepository projectRepository;
    @Mock
    private PortfolioRepository portfolioRepository;
    @Mock
    private UserRepository userRepository;

    private ProjectService projectService;

    @BeforeEach
    void setUp() {
        projectService = new ProjectService(projectRepository, portfolioRepository, userRepository);
    }

    @Test
    void shouldDenyProjectManagerAccessToPortfolioComposition() {
        User projectManager = user(12L, UserRole.PROJECT_MANAGER);
        when(userRepository.findByUsername("pm")).thenReturn(Optional.of(projectManager));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> projectService.getProjectsByPortfolio(
                        5L, "pm", null, null, null, 0, 20, null
                )
        );

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());
        verify(portfolioRepository, never()).findById(5L);
    }

    @Test
    void shouldDenyAdministratorProjectListAccess() {
        User admin = user(1L, UserRole.ADMIN);
        when(userRepository.findByUsername("admin")).thenReturn(Optional.of(admin));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> projectService.getProjects(
                        "admin", null, null, null, null, 0, 20, null
                )
        );

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());
        verify(projectRepository, never()).findAccessibleProjects(
                any(), any(), any(), any(), any(), any(), any()
        );
    }

    @Test
    void shouldReturnPagedPortfolioProjectsOnlyForPortfolioOwner() {
        User portfolioManager = user(10L, UserRole.PORTFOLIO_MANAGER);
        User projectManager = user(12L, UserRole.PROJECT_MANAGER);
        when(userRepository.findByUsername("manager")).thenReturn(Optional.of(portfolioManager));

        Portfolio portfolio = new Portfolio(portfolioManager, "Portfolio", null);
        ReflectionTestUtils.setField(portfolio, "id", 5L);
        when(portfolioRepository.findById(5L)).thenReturn(Optional.of(portfolio));

        Project project = new Project(
                portfolio,
                projectManager,
                "ERP rollout",
                null,
                LocalDate.of(2026, 12, 1),
                LocalDate.of(2027, 6, 30)
        );
        ReflectionTestUtils.setField(project, "id", 44L);

        when(projectRepository.findPortfolioProjects(
                eq(5L), eq("erp"), eq(12L), eq(ProjectStatus.PLANNED), any()
        )).thenReturn(new PageImpl<>(List.of(project), PageRequest.of(0, 20), 1));

        PageResponse<ProjectResponse> response = projectService.getProjectsByPortfolio(
                5L, "manager", "ERP", 12L, ProjectStatus.PLANNED, 0, 20, null
        );

        assertEquals(1, response.totalElements());
        assertEquals(44L, response.content().getFirst().id());
        assertEquals(5L, response.content().getFirst().portfolioId());
        verify(projectRepository).findPortfolioProjects(
                eq(5L), eq("erp"), eq(12L), eq(ProjectStatus.PLANNED), any()
        );
    }

    @Test
    void projectManagerReceivesOnlyAssignedProjectsInPagedProjectList() {
        User projectManager = user(12L, UserRole.PROJECT_MANAGER);
        when(userRepository.findByUsername("pm")).thenReturn(Optional.of(projectManager));

        Project project = project(
                new Portfolio(user(10L, UserRole.PORTFOLIO_MANAGER), "Portfolio", null),
                projectManager
        );
        ReflectionTestUtils.setField(project, "id", 50L);

        when(projectRepository.findAccessibleProjects(
                eq(null), eq(12L), eq("erp"), eq(null), eq(null), eq(null), any()
        )).thenReturn(new PageImpl<>(List.of(project), PageRequest.of(0, 20), 1));

        PageResponse<ProjectResponse> response = projectService.getProjects(
                "pm", "ERP", null, null, null, 0, 20, null
        );

        assertEquals(1, response.totalElements());
        assertEquals(50L, response.content().getFirst().id());
        verify(projectRepository).findAccessibleProjects(
                eq(null), eq(12L), eq("erp"), eq(null), eq(null), eq(null), any()
        );
    }

    private Project project(Portfolio portfolio, User manager) {
        return new Project(
                portfolio,
                manager,
                "Project",
                null,
                LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 12, 31)
        );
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
