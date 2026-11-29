package com.example.portfolioapi.service;

import com.example.portfolioapi.dto.project.CreateProjectRequest;
import com.example.portfolioapi.dto.project.ProjectResponse;
import com.example.portfolioapi.dto.project.TransferProjectRequest;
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
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProjectServiceTest {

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
    void createsProjectInsidePortfolioAndAssignsActiveProjectManager() {
        User portfolioManager = user(10L, UserRole.PORTFOLIO_MANAGER);
        User projectManager = user(12L, UserRole.PROJECT_MANAGER);
        Portfolio portfolio = portfolio(5L, portfolioManager);

        when(userRepository.findByUsername("portfolio-manager")).thenReturn(Optional.of(portfolioManager));
        when(portfolioRepository.findById(5L)).thenReturn(Optional.of(portfolio));
        when(userRepository.findById(12L)).thenReturn(Optional.of(projectManager));
        when(projectRepository.saveAndFlush(any(Project.class))).thenAnswer(invocation -> {
            Project saved = invocation.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", 50L);
            return saved;
        });

        ProjectResponse response = projectService.createProject(
                5L,
                new CreateProjectRequest(
                        12L,
                        "ERP rollout",
                        "ERP implementation",
                        LocalDate.of(2026, 12, 1),
                        LocalDate.of(2027, 6, 30)
                ),
                "portfolio-manager"
        );

        assertEquals(50L, response.id());
        assertEquals(5L, response.portfolioId());
        assertEquals(12L, response.managerId());
        assertEquals(ProjectStatus.PLANNED, response.status());
        verify(projectRepository).saveAndFlush(any(Project.class));
    }

    @Test
    void rejectsInactiveOrWrongRoleProjectManager() {
        User portfolioManager = user(10L, UserRole.PORTFOLIO_MANAGER);
        User wrongRole = user(12L, UserRole.PORTFOLIO_MANAGER);
        Portfolio portfolio = portfolio(5L, portfolioManager);

        when(userRepository.findByUsername("portfolio-manager")).thenReturn(Optional.of(portfolioManager));
        when(portfolioRepository.findById(5L)).thenReturn(Optional.of(portfolio));
        when(userRepository.findById(12L)).thenReturn(Optional.of(wrongRole));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> projectService.createProject(
                        5L,
                        new CreateProjectRequest(
                                12L, "ERP", null,
                                LocalDate.of(2026, 12, 1),
                                LocalDate.of(2027, 6, 30)
                        ),
                        "portfolio-manager"
                )
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verify(projectRepository, never()).saveAndFlush(any(Project.class));
    }

    @Test
    void transfersProjectBetweenPortfoliosOwnedBySameManagerAndPreservesProjectManager() {
        User portfolioManager = user(10L, UserRole.PORTFOLIO_MANAGER);
        User projectManager = user(12L, UserRole.PROJECT_MANAGER);
        Portfolio source = portfolio(5L, portfolioManager);
        Portfolio target = portfolio(8L, portfolioManager);
        Project project = project(source, projectManager, ProjectStatus.IN_PROGRESS);

        when(userRepository.findByUsername("portfolio-manager")).thenReturn(Optional.of(portfolioManager));
        when(projectRepository.findByIdForUpdate(50L)).thenReturn(Optional.of(project));
        when(portfolioRepository.findById(8L)).thenReturn(Optional.of(target));
        when(projectRepository.saveAndFlush(any(Project.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ProjectResponse response = projectService.transferProject(
                50L,
                new TransferProjectRequest(8L),
                "portfolio-manager"
        );

        assertEquals(8L, response.portfolioId());
        assertEquals(12L, response.managerId());
        assertEquals(ProjectStatus.IN_PROGRESS, response.status());
        assertSame(target, project.getPortfolio());
    }

    @Test
    void cannotTransferProjectToPortfolioOwnedByAnotherManager() {
        User portfolioManager = user(10L, UserRole.PORTFOLIO_MANAGER);
        User otherPortfolioManager = user(11L, UserRole.PORTFOLIO_MANAGER);
        User projectManager = user(12L, UserRole.PROJECT_MANAGER);
        Project project = project(portfolio(5L, portfolioManager), projectManager, ProjectStatus.PLANNED);
        Portfolio target = portfolio(8L, otherPortfolioManager);

        when(userRepository.findByUsername("portfolio-manager")).thenReturn(Optional.of(portfolioManager));
        when(projectRepository.findByIdForUpdate(50L)).thenReturn(Optional.of(project));
        when(portfolioRepository.findById(8L)).thenReturn(Optional.of(target));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> projectService.transferProject(50L, new TransferProjectRequest(8L), "portfolio-manager")
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        verify(projectRepository, never()).saveAndFlush(any(Project.class));
    }

    @Test
    void cannotTransferCancelledProject() {
        User portfolioManager = user(10L, UserRole.PORTFOLIO_MANAGER);
        User projectManager = user(12L, UserRole.PROJECT_MANAGER);
        Project project = project(portfolio(5L, portfolioManager), projectManager, ProjectStatus.CANCELLED);

        when(userRepository.findByUsername("portfolio-manager")).thenReturn(Optional.of(portfolioManager));
        when(projectRepository.findByIdForUpdate(50L)).thenReturn(Optional.of(project));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> projectService.transferProject(50L, new TransferProjectRequest(8L), "portfolio-manager")
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        verify(portfolioRepository, never()).findById(8L);
    }

    @Test
    void cancelsPlannedProject() {
        User portfolioManager = user(10L, UserRole.PORTFOLIO_MANAGER);
        User projectManager = user(12L, UserRole.PROJECT_MANAGER);
        Project project = project(portfolio(5L, portfolioManager), projectManager, ProjectStatus.PLANNED);

        when(userRepository.findByUsername("portfolio-manager")).thenReturn(Optional.of(portfolioManager));
        when(projectRepository.findByIdForUpdate(50L)).thenReturn(Optional.of(project));
        when(projectRepository.saveAndFlush(any(Project.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ProjectResponse response = projectService.cancelProject(50L, "portfolio-manager");

        assertEquals(ProjectStatus.CANCELLED, response.status());
    }

    @Test
    void completedProjectCannotBeCancelled() {
        User portfolioManager = user(10L, UserRole.PORTFOLIO_MANAGER);
        User projectManager = user(12L, UserRole.PROJECT_MANAGER);
        Project project = project(portfolio(5L, portfolioManager), projectManager, ProjectStatus.COMPLETED);

        when(userRepository.findByUsername("portfolio-manager")).thenReturn(Optional.of(portfolioManager));
        when(projectRepository.findByIdForUpdate(50L)).thenReturn(Optional.of(project));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> projectService.cancelProject(50L, "portfolio-manager")
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        verify(projectRepository, never()).saveAndFlush(any(Project.class));
    }


    @Test
    void cannotTransferProjectToTheSamePortfolio() {
        User portfolioManager = user(10L, UserRole.PORTFOLIO_MANAGER);
        User projectManager = user(12L, UserRole.PROJECT_MANAGER);
        Portfolio source = portfolio(5L, portfolioManager);
        Project project = project(source, projectManager, ProjectStatus.PLANNED);

        when(userRepository.findByUsername("portfolio-manager")).thenReturn(Optional.of(portfolioManager));
        when(projectRepository.findByIdForUpdate(50L)).thenReturn(Optional.of(project));
        when(portfolioRepository.findById(5L)).thenReturn(Optional.of(source));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> projectService.transferProject(50L, new TransferProjectRequest(5L), "portfolio-manager")
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        verify(projectRepository, never()).saveAndFlush(any(Project.class));
    }

    @Test
    void projectManagerCannotCancelProject() {
        User projectManager = user(12L, UserRole.PROJECT_MANAGER);
        when(userRepository.findByUsername("project-manager")).thenReturn(Optional.of(projectManager));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> projectService.cancelProject(50L, "project-manager")
        );

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());
        verify(projectRepository, never()).findByIdForUpdate(50L);
    }

    private Portfolio portfolio(Long id, User manager) {
        Portfolio portfolio = new Portfolio(manager, "Portfolio " + id, null);
        ReflectionTestUtils.setField(portfolio, "id", id);
        return portfolio;
    }

    private Project project(Portfolio portfolio, User manager, ProjectStatus status) {
        Project project = new Project(
                portfolio,
                manager,
                "Project",
                null,
                LocalDate.of(2026, 1, 1),
                LocalDate.of(2027, 1, 1)
        );
        ReflectionTestUtils.setField(project, "id", 50L);
        project.setStatus(status);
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
