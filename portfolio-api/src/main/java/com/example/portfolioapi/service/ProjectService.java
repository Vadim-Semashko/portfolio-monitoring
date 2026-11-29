package com.example.portfolioapi.service;

import com.example.portfolioapi.dto.common.PageResponse;
import com.example.portfolioapi.dto.project.CreateProjectRequest;
import com.example.portfolioapi.dto.project.ProjectResponse;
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
    public ProjectResponse createProject(CreateProjectRequest request, String username) {
        User currentUser = getActiveUser(username);

        if (!hasRole(currentUser, PORTFOLIO_MANAGER)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Создавать проекты может только руководитель портфеля"
            );
        }

        Portfolio portfolio = portfolioRepository.findById(request.portfolioId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Портфель не найден"));

        if (!portfolio.getManager().getId().equals(currentUser.getId())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Портфель не найден");
        }

        User manager = userRepository.findById(request.managerId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Руководитель проекта не найден"));

        if (!manager.isActive() || !hasRole(manager, PROJECT_MANAGER)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Выбранный пользователь не может руководить проектом"
            );
        }

        if (request.endDate().isBefore(request.startDate())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Дата завершения не может быть раньше даты начала"
            );
        }

        Project project = new Project(
                portfolio,
                manager,
                request.name(),
                request.description(),
                request.startDate(),
                request.endDate()
        );

        return toResponse(projectRepository.save(project));
    }

    @Transactional(readOnly = true)
    public List<ProjectResponse> getProjects(String username) {
        User user = getActiveUser(username);
        String role = user.getRole().getName();

        List<Project> projects = switch (role) {
            case PORTFOLIO_MANAGER -> projectRepository.findByPortfolioManagerId(user.getId());
            case PROJECT_MANAGER -> projectRepository.findByManagerId(user.getId());
            default -> throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Администратор не имеет доступа к данным проектов"
            );
        };

        return projects.stream().map(this::toResponse).toList();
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
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Проект не найден"));

        if (!canViewProject(user, project)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Проект не найден");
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

        if (!PORTFOLIO_MANAGER.equals(user.getRole().getName())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Состав портфеля доступен только руководителю портфеля"
            );
        }

        Portfolio portfolio = portfolioRepository.findById(portfolioId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Портфель не найден"));

        if (!portfolio.getManager().getId().equals(user.getId())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Портфель не найден");
        }

        Pageable pageable = PageRequest.of(page, size, buildPortfolioProjectSort(sortParameters));
        String normalizedSearch = search == null ? "" : search.trim().toLowerCase(Locale.ROOT);

        Page<ProjectResponse> result = projectRepository
                .findPortfolioProjects(portfolioId, normalizedSearch, managerId, status, pageable)
                .map(this::toResponse);

        return PageResponse.from(result);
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

    private Sort buildPortfolioProjectSort(List<String> sortParameters) {
        if (sortParameters == null || sortParameters.isEmpty()) {
            return Sort.by(Sort.Order.asc("startDate"));
        }

        List<Sort.Order> orders = new ArrayList<>();
        for (String parameter : sortParameters) {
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

    private boolean hasRole(User user, String role) {
        return role.equals(user.getRole().getName());
    }

    private User getActiveUser(String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Пользователь не найден"));

        if (!user.isActive()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Учётная запись неактивна");
        }

        return user;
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
