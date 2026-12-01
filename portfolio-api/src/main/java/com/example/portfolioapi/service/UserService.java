package com.example.portfolioapi.service;

import com.example.portfolioapi.dto.common.PageResponse;
import com.example.portfolioapi.dto.user.ChangeUserRoleRequest;
import com.example.portfolioapi.dto.user.ChangeUserStatusRequest;
import com.example.portfolioapi.dto.user.CreateUserRequest;
import com.example.portfolioapi.dto.user.UpdateUserRequest;
import com.example.portfolioapi.dto.user.UserResponse;
import com.example.portfolioapi.dto.user.UserRole;
import com.example.portfolioapi.entity.Role;
import com.example.portfolioapi.entity.User;
import com.example.portfolioapi.repository.PortfolioRepository;
import com.example.portfolioapi.repository.ProjectRepository;
import com.example.portfolioapi.repository.RoleRepository;
import com.example.portfolioapi.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
public class UserService {

    private static final String ADMIN_ROLE = UserRole.ADMIN.name();

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PortfolioRepository portfolioRepository;
    private final ProjectRepository projectRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(
            UserRepository userRepository,
            RoleRepository roleRepository,
            PortfolioRepository portfolioRepository,
            ProjectRepository projectRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.portfolioRepository = portfolioRepository;
        this.projectRepository = projectRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public UserResponse createUser(CreateUserRequest request) {
        if (userRepository.existsByUsername(request.username())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Пользователь с таким логином уже существует");
        }

        if (userRepository.existsByEmail(request.email())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Пользователь с таким email уже существует");
        }

        Role role = roleRepository.findByName(request.role().name())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                        "В справочнике ролей отсутствует роль " + request.role().name()));

        User user = new User(
                role,
                request.username(),
                passwordEncoder.encode(request.password()),
                request.fullName(),
                request.email()
        );

        return toResponse(userRepository.save(user));
    }

    @Transactional(readOnly = true)
    public PageResponse<UserResponse> getUsers(
            String search,
            UserRole role,
            Boolean active,
            int page,
            int size,
            List<String> sortParameters
    ) {
        Pageable pageable = PageRequest.of(page, size, buildSort(sortParameters));
        Specification<User> specification = buildSpecification(search, role, active);

        Page<UserResponse> result = userRepository.findAll(specification, pageable)
                .map(this::toResponse);

        return PageResponse.from(result);
    }

    @Transactional(readOnly = true)
    public UserResponse getUser(Long id) {
        return toResponse(findUser(id));
    }

    @Transactional
    public UserResponse updateUser(Long id, UpdateUserRequest request) {
        if (request.fullName() == null && request.email() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Необходимо передать хотя бы одно поле для изменения");
        }

        User user = findUser(id);

        if (request.fullName() != null) {
            user.setFullName(request.fullName());
        }

        if (request.email() != null && !request.email().equals(user.getEmail())) {
            if (userRepository.existsByEmailAndIdNot(request.email(), id)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Пользователь с таким email уже существует");
            }
            user.setEmail(request.email());
        }

        return toResponse(user);
    }

    @Transactional
    public UserResponse changeUserRole(Long id, ChangeUserRoleRequest request) {
        User user = findUser(id);
        UserRole currentRole = toUserRole(user);

        if (currentRole == request.role()) {
            return toResponse(user);
        }

        ensureUserHasNoAssignments(user);
        ensureActiveAdminWillRemain(user, user.isActive() && request.role() == UserRole.ADMIN);

        Role newRole = roleRepository.findByName(request.role().name())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                        "В справочнике ролей отсутствует роль " + request.role().name()));

        user.setRole(newRole);
        return toResponse(user);
    }

    @Transactional
    public UserResponse changeUserStatus(Long id, ChangeUserStatusRequest request) {
        User user = findUser(id);
        boolean newStatus = request.active();

        if (user.isActive() == newStatus) {
            return toResponse(user);
        }

        if (!newStatus) {
            ensureUserHasNoAssignments(user);
            ensureActiveAdminWillRemain(user, false);
        }

        user.setActive(newStatus);
        return toResponse(user);
    }

    private User findUser(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Пользователь не найден"));
    }

    private void ensureUserHasNoAssignments(User user) {
        if (portfolioRepository.existsByManagerId(user.getId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Нельзя деактивировать пользователя или изменить его роль: "
                            + "он является руководителем портфеля. Сначала переназначьте портфели.");
        }

        if (projectRepository.existsByManagerId(user.getId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Нельзя деактивировать пользователя или изменить его роль: "
                            + "он назначен руководителем проекта. Сначала переназначьте проекты.");
        }
    }

    private void ensureActiveAdminWillRemain(User user, boolean willBeActiveAdmin) {
        boolean isActiveAdmin = user.isActive() && toUserRole(user) == UserRole.ADMIN;

        if (isActiveAdmin && !willBeActiveAdmin
                && userRepository.countByRole_NameAndActiveTrue(ADMIN_ROLE) <= 1) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Нельзя отключить или изменить роль последнего активного администратора");
        }
    }

    private Specification<User> buildSpecification(String search, UserRole role, Boolean active) {
        return (root, query, criteriaBuilder) -> {
            List<jakarta.persistence.criteria.Predicate> predicates = new ArrayList<>();

            if (role != null) {
                predicates.add(criteriaBuilder.equal(root.get("role").get("name"), role.name()));
            }

            if (active != null) {
                predicates.add(criteriaBuilder.equal(root.get("active"), active));
            }

            if (search != null && !search.isBlank()) {
                String pattern = "%" + search.trim().toLowerCase(Locale.ROOT) + "%";
                predicates.add(criteriaBuilder.or(
                        criteriaBuilder.like(criteriaBuilder.lower(root.get("username")), pattern),
                        criteriaBuilder.like(criteriaBuilder.lower(root.get("fullName")), pattern),
                        criteriaBuilder.like(criteriaBuilder.lower(root.get("email")), pattern)
                ));
            }

            return criteriaBuilder.and(predicates.toArray(jakarta.persistence.criteria.Predicate[]::new));
        };
    }

    private Sort buildSort(List<String> sortParameters) {
        if (sortParameters == null || sortParameters.isEmpty()) {
            return Sort.by(Sort.Direction.ASC, "id");
        }

        List<Sort.Order> orders = new ArrayList<>();
        for (String parameter : SortParameters.normalize(sortParameters)) {
            String[] parts = parameter.split(",", -1);
            if (parts.length != 2) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Сортировка должна иметь формат field,asc или field,desc");
            }

            String field = parts[0].trim();
            String property = switch (field) {
                case "id", "username", "fullName", "email", "active" -> field;
                case "role" -> "role.name";
                default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Сортировка по полю " + field + " не поддерживается");
            };

            Sort.Direction direction;
            try {
                direction = Sort.Direction.fromString(parts[1].trim());
            } catch (IllegalArgumentException exception) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Направление сортировки должно быть asc или desc");
            }

            orders.add(new Sort.Order(direction, property));
        }

        return Sort.by(orders);
    }

    private UserRole toUserRole(User user) {
        return UserRole.valueOf(user.getRole().getName());
    }

    private UserResponse toResponse(User user) {
        return new UserResponse(
                user.getId(),
                user.getUsername(),
                user.getFullName(),
                user.getEmail(),
                toUserRole(user),
                user.isActive()
        );
    }
}
