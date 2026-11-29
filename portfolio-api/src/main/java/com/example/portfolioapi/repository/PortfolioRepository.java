package com.example.portfolioapi.repository;

import com.example.portfolioapi.entity.Portfolio;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PortfolioRepository extends JpaRepository<Portfolio, Long> {

    @EntityGraph(attributePaths = "manager")
    Page<Portfolio> findByManagerIdAndNameContainingIgnoreCase(Long managerId, String name, Pageable pageable);

    boolean existsByManagerId(Long managerId);

    @Override
    @EntityGraph(attributePaths = "manager")
    Optional<Portfolio> findById(Long id);
}
