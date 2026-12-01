package com.example.portfolioapi.service;

import com.example.portfolioapi.dto.common.PageResponse;
import com.example.portfolioapi.dto.portfolio.CreatePortfolioRequest;
import com.example.portfolioapi.dto.portfolio.PortfolioResponse;
import com.example.portfolioapi.entity.Portfolio;
import com.example.portfolioapi.entity.User;
import com.example.portfolioapi.repository.PortfolioRepository;
import com.example.portfolioapi.repository.UserRepository;
import jakarta.persistence.EntityManager;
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
public class PortfolioService {

    private static final String PORTFOLIO_MANAGER = "PORTFOLIO_MANAGER";

    private final PortfolioRepository portfolioRepository;
    private final UserRepository userRepository;
    private final EntityManager entityManager;

    public PortfolioService(
            PortfolioRepository portfolioRepository,
            UserRepository userRepository,
            EntityManager entityManager
    ) {
        this.portfolioRepository = portfolioRepository;
        this.userRepository = userRepository;
        this.entityManager = entityManager;
    }

    @Transactional
    public PortfolioResponse createPortfolio(CreatePortfolioRequest request, String username) {
        User user = getActiveUser(username);
        requirePortfolioManager(user);

        Portfolio portfolio = new Portfolio(user, request.name(), request.description());
        Portfolio saved = portfolioRepository.saveAndFlush(portfolio);

        entityManager.refresh(saved);

        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public PageResponse<PortfolioResponse> getPortfolios(
            String username,
            String search,
            int page,
            int size,
            List<String> sortParameters
    ) {
        User user = getActiveUser(username);
        requirePortfolioManager(user);

        Pageable pageable = PageRequest.of(page, size, buildSort(sortParameters));
        String normalizedSearch = search == null ? "" : search.trim().toLowerCase(Locale.ROOT);

        Page<PortfolioResponse> result = portfolioRepository
                .findByManagerIdAndNameContainingIgnoreCase(user.getId(), normalizedSearch, pageable)
                .map(this::toResponse);

        return PageResponse.from(result);
    }

    @Transactional(readOnly = true)
    public PortfolioResponse getPortfolio(Long portfolioId, String username) {
        User user = getActiveUser(username);
        requirePortfolioManager(user);

        Portfolio portfolio = portfolioRepository.findById(portfolioId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Портфель не найден"));

        if (!portfolio.getManager().getId().equals(user.getId())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Портфель не найден");
        }

        return toResponse(portfolio);
    }

    private User getActiveUser(String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Пользователь не найден"));

        if (!user.isActive()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Учётная запись неактивна");
        }

        return user;
    }

    private void requirePortfolioManager(User user) {
        if (!PORTFOLIO_MANAGER.equals(user.getRole().getName())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Операция доступна только руководителю портфеля"
            );
        }
    }

    private Sort buildSort(List<String> sortParameters) {
        if (sortParameters == null || sortParameters.isEmpty()) {
            return Sort.by(Sort.Order.desc("createdAt"));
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
                case "createdAt" -> "createdAt";
                default -> throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Сортировка по указанному полю портфеля не поддерживается"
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

    private PortfolioResponse toResponse(Portfolio portfolio) {
        return new PortfolioResponse(
                portfolio.getId(),
                portfolio.getManager().getId(),
                portfolio.getManager().getFullName(),
                portfolio.getName(),
                portfolio.getDescription(),
                portfolio.getCreatedAt()
        );
    }
}
