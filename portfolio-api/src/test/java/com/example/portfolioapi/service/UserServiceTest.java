package com.example.portfolioapi.service;

import com.example.portfolioapi.dto.user.ChangeUserRoleRequest;
import com.example.portfolioapi.dto.user.ChangeUserStatusRequest;
import com.example.portfolioapi.dto.user.UserRole;
import com.example.portfolioapi.entity.Role;
import com.example.portfolioapi.entity.User;
import com.example.portfolioapi.repository.PortfolioRepository;
import com.example.portfolioapi.repository.ProjectRepository;
import com.example.portfolioapi.repository.RoleRepository;
import com.example.portfolioapi.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private RoleRepository roleRepository;
    @Mock
    private PortfolioRepository portfolioRepository;
    @Mock
    private ProjectRepository projectRepository;
    @Mock
    private PasswordEncoder passwordEncoder;

    private UserService userService;

    @BeforeEach
    void setUp() {
        userService = new UserService(
                userRepository,
                roleRepository,
                portfolioRepository,
                projectRepository,
                passwordEncoder
        );
    }

    @Test
    void shouldRejectRoleChangeWhenUserManagesPortfolio() {
        User user = user(10L, UserRole.PORTFOLIO_MANAGER, true);
        when(userRepository.findById(10L)).thenReturn(Optional.of(user));
        when(portfolioRepository.existsByManagerId(10L)).thenReturn(true);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> userService.changeUserRole(
                        10L,
                        new ChangeUserRoleRequest(UserRole.PROJECT_MANAGER)
                )
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        verify(projectRepository, never()).existsByManagerId(10L);
        verify(roleRepository, never()).findByName(UserRole.PROJECT_MANAGER.name());
    }

    @Test
    void shouldRejectRoleChangeWhenUserIsAssignedToProject() {
        User user = user(11L, UserRole.PROJECT_MANAGER, true);
        when(userRepository.findById(11L)).thenReturn(Optional.of(user));
        when(portfolioRepository.existsByManagerId(11L)).thenReturn(false);
        when(projectRepository.existsByManagerId(11L)).thenReturn(true);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> userService.changeUserRole(
                        11L,
                        new ChangeUserRoleRequest(UserRole.PORTFOLIO_MANAGER)
                )
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        verify(roleRepository, never()).findByName(UserRole.PORTFOLIO_MANAGER.name());
    }

    @Test
    void shouldRejectDeactivationWhenUserIsAssignedToProject() {
        User user = user(12L, UserRole.PROJECT_MANAGER, true);
        when(userRepository.findById(12L)).thenReturn(Optional.of(user));
        when(portfolioRepository.existsByManagerId(12L)).thenReturn(false);
        when(projectRepository.existsByManagerId(12L)).thenReturn(true);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> userService.changeUserStatus(12L, new ChangeUserStatusRequest(false))
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        assertEquals(true, user.isActive());
    }

    @Test
    void shouldRejectRoleChangeOfLastActiveAdministrator() {
        User user = user(14L, UserRole.ADMIN, true);
        when(userRepository.findById(14L)).thenReturn(Optional.of(user));
        when(portfolioRepository.existsByManagerId(14L)).thenReturn(false);
        when(projectRepository.existsByManagerId(14L)).thenReturn(false);
        when(userRepository.countByRole_NameAndActiveTrue(UserRole.ADMIN.name())).thenReturn(1L);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> userService.changeUserRole(
                        14L,
                        new ChangeUserRoleRequest(UserRole.PROJECT_MANAGER)
                )
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        verify(roleRepository, never()).findByName(UserRole.PROJECT_MANAGER.name());
    }

    @Test
    void shouldRejectDeactivationOfLastActiveAdministrator() {
        User user = user(13L, UserRole.ADMIN, true);
        when(userRepository.findById(13L)).thenReturn(Optional.of(user));
        when(portfolioRepository.existsByManagerId(13L)).thenReturn(false);
        when(projectRepository.existsByManagerId(13L)).thenReturn(false);
        when(userRepository.countByRole_NameAndActiveTrue(UserRole.ADMIN.name())).thenReturn(1L);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> userService.changeUserStatus(13L, new ChangeUserStatusRequest(false))
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        assertEquals(true, user.isActive());
    }

    private User user(Long id, UserRole role, boolean active) {
        Role roleEntity = new Role(role.name(), role.name());
        User user = new User(roleEntity, "user" + id, "password-hash", "Test User", "user" + id + "@example.com");
        ReflectionTestUtils.setField(user, "id", id);
        user.setActive(active);
        return user;
    }
}
