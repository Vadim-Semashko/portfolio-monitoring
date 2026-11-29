package com.example.portfolioapi.repository;

import com.example.portfolioapi.entity.Project;
import com.example.portfolioapi.entity.ProjectStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ProjectRepository extends JpaRepository<Project, Long> {

    @EntityGraph(attributePaths = {"portfolio", "manager"})
    List<Project> findByPortfolioId(Long portfolioId);

    @EntityGraph(attributePaths = {"portfolio", "manager"})
    List<Project> findByManagerId(Long managerId);

    boolean existsByManagerId(Long managerId);

    @EntityGraph(attributePaths = {"portfolio", "manager"})
    List<Project> findByStatus(ProjectStatus status);

    @EntityGraph(attributePaths = {"portfolio", "manager"})
    List<Project> findByPortfolioIdAndStatus(Long portfolioId, ProjectStatus status);

    @EntityGraph(attributePaths = {"portfolio", "manager"})
    @Query("""
        SELECT p
        FROM Project p
        WHERE p.portfolio.manager.id = :managerId
        """)
    List<Project> findByPortfolioManagerId(@Param("managerId") Long managerId);

    @EntityGraph(attributePaths = {"portfolio", "manager"})
    @Query(
            value = """
                SELECT p
                FROM Project p
                WHERE (
                    (:portfolioManagerId IS NOT NULL AND p.portfolio.manager.id = :portfolioManagerId)
                    OR
                    (:projectManagerId IS NOT NULL AND p.manager.id = :projectManagerId)
                )
                  AND (:search = '' OR LOWER(p.name) LIKE CONCAT('%', :search, '%'))
                  AND (:portfolioId IS NULL OR p.portfolio.id = :portfolioId)
                  AND (:managerId IS NULL OR p.manager.id = :managerId)
                  AND (:status IS NULL OR p.status = :status)
                """,
            countQuery = """
                SELECT COUNT(p)
                FROM Project p
                WHERE (
                    (:portfolioManagerId IS NOT NULL AND p.portfolio.manager.id = :portfolioManagerId)
                    OR
                    (:projectManagerId IS NOT NULL AND p.manager.id = :projectManagerId)
                )
                  AND (:search = '' OR LOWER(p.name) LIKE CONCAT('%', :search, '%'))
                  AND (:portfolioId IS NULL OR p.portfolio.id = :portfolioId)
                  AND (:managerId IS NULL OR p.manager.id = :managerId)
                  AND (:status IS NULL OR p.status = :status)
                """
    )
    Page<Project> findAccessibleProjects(
            @Param("portfolioManagerId") Long portfolioManagerId,
            @Param("projectManagerId") Long projectManagerId,
            @Param("search") String search,
            @Param("portfolioId") Long portfolioId,
            @Param("managerId") Long managerId,
            @Param("status") ProjectStatus status,
            Pageable pageable
    );

    @EntityGraph(attributePaths = {"portfolio", "manager"})
    @Query(
            value = """
                SELECT p
                FROM Project p
                WHERE p.portfolio.id = :portfolioId
                  AND (:search = '' OR LOWER(p.name) LIKE CONCAT('%', :search, '%'))
                  AND (:managerId IS NULL OR p.manager.id = :managerId)
                  AND (:status IS NULL OR p.status = :status)
                """,
            countQuery = """
                SELECT COUNT(p)
                FROM Project p
                WHERE p.portfolio.id = :portfolioId
                  AND (:search = '' OR LOWER(p.name) LIKE CONCAT('%', :search, '%'))
                  AND (:managerId IS NULL OR p.manager.id = :managerId)
                  AND (:status IS NULL OR p.status = :status)
                """
    )
    Page<Project> findPortfolioProjects(
            @Param("portfolioId") Long portfolioId,
            @Param("search") String search,
            @Param("managerId") Long managerId,
            @Param("status") ProjectStatus status,
            Pageable pageable
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Project p WHERE p.id = :id")
    Optional<Project> findByIdForUpdate(@Param("id") Long id);

    @EntityGraph(attributePaths = {"portfolio", "manager"})
    List<Project> findAllBy();

    @Override
    @EntityGraph(attributePaths = {"portfolio", "manager"})
    Optional<Project> findById(Long id);
}
