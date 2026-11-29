package com.example.portfolioapi.service;

import com.example.portfolioapi.entity.Project;
import com.example.portfolioapi.entity.ProjectStatus;
import com.example.portfolioapi.entity.User;
import com.example.portfolioapi.repository.ProjectRepository;
import com.example.portfolioapi.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ProjectAccessService {

    private final ProjectRepository projectRepository;
    private final UserRepository userRepository;

    public ProjectAccessService(ProjectRepository projectRepository, UserRepository userRepository) {
        this.projectRepository = projectRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public Project requireViewAccess(Long projectId, String username) {
        User user = getCurrentUser(username);
        requireNonAdmin(user);
        Project project = getProject(projectId);

        boolean allowed = isPortfolioManager(user, project) || isProjectManager(user, project);

        if (!allowed) {
            throw notFound();
        }

        return project;
    }

    @Transactional
    public Project requireManageAccess(Long projectId, String username) {
        User user = getCurrentUser(username);
        requireNonAdmin(user);
        Project project = getProjectForUpdate(projectId);

        if (isPortfolioManager(user, project)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Руководитель портфеля может просматривать проект, но не изменять его план и фактические данные"
            );
        }

        if (!isProjectManager(user, project)) {
            throw notFound();
        }

        requireNotCancelled(project);
        return project;
    }

    @Transactional
    public Project requireCalculationAccess(Long projectId, String username) {
        User user = getCurrentUser(username);
        requireNonAdmin(user);
        Project project = getProjectForUpdate(projectId);

        if (!isPortfolioManager(user, project) && !isProjectManager(user, project)) {
            throw notFound();
        }

        requireNotCancelled(project);
        return project;
    }

    private void requireNotCancelled(Project project) {
        if (project.getStatus() == ProjectStatus.CANCELLED) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Отменённый проект доступен только для просмотра истории"
            );
        }
    }

    private void requireNonAdmin(User user) {
        if ("ADMIN".equals(user.getRole().getName())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Администратор не имеет доступа к данным проектов"
            );
        }
    }

    private boolean isPortfolioManager(User user, Project project) {
        return "PORTFOLIO_MANAGER".equals(user.getRole().getName())
                && project.getPortfolio().getManager().getId().equals(user.getId());
    }

    private boolean isProjectManager(User user, Project project) {
        return "PROJECT_MANAGER".equals(user.getRole().getName())
                && project.getManager().getId().equals(user.getId());
    }

    private User getCurrentUser(String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(this::notFound);

        if (!user.isActive()) {
            throw notFound();
        }

        return user;
    }

    private Project getProject(Long id) {
        return projectRepository.findById(id)
                .orElseThrow(this::notFound);
    }

    private Project getProjectForUpdate(Long id) {
        return projectRepository.findByIdForUpdate(id)
                .orElseThrow(this::notFound);
    }

    private ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Проект не найден");
    }
}
