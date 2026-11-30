package com.example.portfolioapi.repository;

import com.example.portfolioapi.entity.Forecast;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ForecastRepository extends JpaRepository<Forecast, Long>, JpaSpecificationExecutor<Forecast> {

    @EntityGraph(attributePaths = "calculation")
    Optional<Forecast> findByCalculationId(Long calculationId);

    @EntityGraph(attributePaths = "calculation")
    List<Forecast> findByCalculationIdIn(Collection<Long> calculationIds);

    @EntityGraph(attributePaths = "calculation")
    @Query("""
        SELECT f
        FROM Forecast f
        JOIN FETCH f.calculation c
        WHERE c.project.id = :projectId
        ORDER BY c.reportDate DESC
        """)
    List<Forecast> findHistoryByProjectId(@Param("projectId") Long projectId);

    @Override
    @EntityGraph(attributePaths = "calculation")
    Page<Forecast> findAll(Specification<Forecast> specification, Pageable pageable);
}
