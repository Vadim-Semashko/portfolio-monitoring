package com.example.portfolioapi.service;

import com.example.portfolioapi.dto.common.PageResponse;
import com.example.portfolioapi.dto.project.CreateProjectRequest;
import com.example.portfolioapi.dto.project.ProjectResponse;
import com.example.portfolioapi.dto.project.TransferProjectRequest;
import com.example.portfolioapi.entity.Portfolio;
import com.example.portfolioapi.entity.Project;
import com.example.portfolioapi.entity.ProjectStatus;
import com.example.portfolioapi.entity.User;
import com.example.portfolioapi.repository.PortfolioRepository;
import com.example.portfolioapi.repository.ProjectRepository;
import com.example.portfolioapi.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
public class ProjectService {

    private static final String PORTFOLIO_MANAGER = "PORTFOLIO_MANAGER";
    private static final String PROJECT_MANAGER = "PROJECT_MANAGER";

    private final ProjectRepository projectRepository;
    private final PortfolioRepository portfolioRepository;
    private final UserRepository userRepository;

    public ProjectService(
            ProjectRepository projectRepository,
            PortfolioRepository portfolioRepository,
            UserRepository userRepository
    ) {
        this.projectRepository = projectRepository;
        this.portfolioRepository = portfolioRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public ProjectResponse createProject(Long portfolioId, CreateProjectRequest request, String username) {
        User currentUser = getActiveUser(username);
        requirePortfolioManager(currentUser);

        Portfolio portfolio = portfolioRepository.findById(portfolioId)
                .orElseThrow(() -> notFound("Портфель не найден"));

        requirePortfolioOwnership(currentUser, portfolio);

        User manager = userRepository.findById(request.managerId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Руководитель проекта не найден"
                ));

        if (!manager.isActive() || !hasRole(manager, PROJECT_MANAGER)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Выбранный пользователь не является активным руководителем проекта"
            );
        }

        validateProjectDates(request);

        Project project = new Project(
                portfolio,
                manager,
                request.name(),
                request.description(),
                request.startDate(),
                request.endDate()
        );

        return toResponse(projectRepository.saveAndFlush(project));
    }

    @Transactional
    public ProjectResponse transferProject(
            Long projectId,
            TransferProjectRequest request,
            String username
    ) {
        User currentUser = getActiveUser(username);
        requirePortfolioManager(currentUser);

        Project project = projectRepository.findByIdForUpdate(projectId)
                .orElseThrow(() -> notFound("Проект не найден"));

        requirePortfolioOwnership(currentUser, project.getPortfolio());

        if (project.getStatus() == ProjectStatus.CANCELLED) {
            throw conflict("Отменённый проект нельзя переносить в другой портфель");
        }

        Portfolio targetPortfolio = portfolioRepository.findById(request.targetPortfolioId())
                .orElseThrow(() -> notFound("Целевой портфель не найден"));

        requirePortfolioOwnership(currentUser, targetPortfolio);

        if (project.getPortfolio().getId().equals(targetPortfolio.getId())) {
            throw conflict("Проект уже находится в выбранном портфеле");
        }

        project.setPortfolio(targetPortfolio);

        return toResponse(projectRepository.saveAndFlush(project));
    }

    @Transactional
    public ProjectResponse cancelProject(Long projectId, String username) {
        User currentUser = getActiveUser(username);
        requirePortfolioManager(currentUser);

        Project project = projectRepository.findByIdForUpdate(projectId)
                .orElseThrow(() -> notFound("Проект не найден"));

        requirePortfolioOwnership(currentUser, project.getPortfolio());

        if (project.getStatus() == ProjectStatus.CANCELLED) {
            throw conflict("Проект уже отменён");
        }

        if (project.getStatus() == ProjectStatus.COMPLETED) {
            throw conflict("Завершённый проект нельзя отменить");
        }

        project.setStatus(ProjectStatus.CANCELLED);
        return toResponse(projectRepository.saveAndFlush(project));
    }

    @Transactional(readOnly = true)
    public PageResponse<ProjectResponse> getProjects(
            String username,
            String search,
            Long portfolioId,
            Long managerId,
            ProjectStatus status,
            int page,
            int size,
            List<String> sortParameters
    ) {
        User user = getActiveUser(username);
        String role = user.getRole().getName();

        Long portfolioManagerId = null;
        Long projectManagerId = null;

        if (PORTFOLIO_MANAGER.equals(role)) {
            portfolioManagerId = user.getId();
        } else if (PROJECT_MANAGER.equals(role)) {
            projectManagerId = user.getId();
        } else {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Администратор не имеет доступа к данным проектов"
            );
        }

        Pageable pageable = PageRequest.of(page, size, buildProjectSort(sortParameters));
        String normalizedSearch = search == null ? "" : search.trim().toLowerCase(Locale.ROOT);

        Page<ProjectResponse> result = projectRepository.findAccessibleProjects(
                        portfolioManagerId,
                        projectManagerId,
                        normalizedSearch,
                        portfolioId,
                        managerId,
                        status,
                        pageable
                )
                .map(this::toResponse);

        return PageResponse.from(result);
    }

    @Transactional(readOnly = true)
    public ProjectResponse getProject(Long projectId, String username) {
        User user = getActiveUser(username);
        if (!PORTFOLIO_MANAGER.equals(user.getRole().getName())
                && !PROJECT_MANAGER.equals(user.getRole().getName())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Операция доступна только руководителю портфеля или руководителю проекта"
            );
        }

        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> notFound("Проект не найден"));

        if (!canViewProject(user, project)) {
            throw notFound("Проект не найден");
        }

        return toResponse(project);
    }

    @Transactional(readOnly = true)
    public PageResponse<ProjectResponse> getProjectsByPortfolio(
            Long portfolioId,
            String username,
            String search,
            Long managerId,
            ProjectStatus status,
            int page,
            int size,
            List<String> sortParameters
    ) {
        User user = getActiveUser(username);
        requirePortfolioManager(user);

        Portfolio portfolio = portfolioRepository.findById(portfolioId)
                .orElseThrow(() -> notFound("Портфель не найден"));

        requirePortfolioOwnership(user, portfolio);

        Pageable pageable = PageRequest.of(page, size, buildPortfolioProjectSort(sortParameters));
        String normalizedSearch = search == null ? "" : search.trim().toLowerCase(Locale.ROOT);

        Page<ProjectResponse> result = projectRepository
                .findPortfolioProjects(portfolioId, normalizedSearch, managerId, status, pageable)
                .map(this::toResponse);

        return PageResponse.from(result);
    }

    private void validateProjectDates(CreateProjectRequest request) {
        if (request.endDate().isBefore(request.startDate())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Дата завершения не может быть раньше даты начала"
            );
        }
    }

    private boolean canViewProject(User user, Project project) {
        String role = user.getRole().getName();

        if (PORTFOLIO_MANAGER.equals(role)) {
            return project.getPortfolio().getManager().getId().equals(user.getId());
        }

        if (PROJECT_MANAGER.equals(role)) {
            return project.getManager().getId().equals(user.getId());
        }

        return false;
    }

    private void requirePortfolioOwnership(User user, Portfolio portfolio) {
        if (!portfolio.getManager().getId().equals(user.getId())) {
            throw notFound("Портфель не найден");
        }
    }

    private void requirePortfolioManager(User user) {
        if (!hasRole(user, PORTFOLIO_MANAGER)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Операция доступна только руководителю портфеля"
            );
        }
    }

    private boolean hasRole(User user, String role) {
        return role.equals(user.getRole().getName());
    }

    private User getActiveUser(String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Пользователь не найден"
                ));

        if (!user.isActive()) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Учётная запись неактивна"
            );
        }

        return user;
    }

    private Sort buildProjectSort(List<String> sortParameters) {
        return buildSort(sortParameters, Sort.Order.asc("startDate"));
    }

    private Sort buildPortfolioProjectSort(List<String> sortParameters) {
        return buildSort(sortParameters, Sort.Order.asc("startDate"));
    }

    private Sort buildSort(List<String> sortParameters, Sort.Order defaultOrder) {
        if (sortParameters == null || sortParameters.isEmpty()) {
            return Sort.by(defaultOrder);
        }

        List<Sort.Order> orders = new ArrayList<>();
        for (String parameter : SortParameters.normalize(sortParameters)) {
            String[] parts = parameter.split(",", -1);
            if (parts.length != 2) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Сортировка должна иметь формат field,asc или field,desc"
                );
            }

            String property = switch (parts[0].trim()) {
                case "name" -> "name";
                case "startDate" -> "startDate";
                case "endDate" -> "endDate";
                case "status" -> "status";
                default -> throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Сортировка по указанному полю проекта не поддерживается"
                );
            };

            Sort.Direction direction;
            try {
                direction = Sort.Direction.fromString(parts[1].trim());
            } catch (IllegalArgumentException exception) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Направление сортировки должно быть asc или desc"
                );
            }

            orders.add(new Sort.Order(direction, property));
        }

        return Sort.by(orders);
    }

    private ResponseStatusException notFound(String message) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, message);
    }

    private ResponseStatusException conflict(String message) {
        return new ResponseStatusException(HttpStatus.CONFLICT, message);
    }

    private ProjectResponse toResponse(Project project) {
        return new ProjectResponse(
                project.getId(),
                project.getPortfolio().getId(),
                project.getPortfolio().getName(),
                project.getManager().getId(),
                project.getManager().getFullName(),
                project.getName(),
                project.getDescription(),
                project.getStartDate(),
                project.getEndDate(),
                project.getStatus()
        );
    }
}
