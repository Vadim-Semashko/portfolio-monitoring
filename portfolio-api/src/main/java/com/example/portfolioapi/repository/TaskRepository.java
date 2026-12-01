package com.example.portfolioapi.repository;

import com.example.portfolioapi.entity.Task;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.List;

public interface TaskRepository extends JpaRepository<Task, Long> {

    List<Task> findByPlanId(Long planId);

    Page<Task> findByPlanIdAndNameContainingIgnoreCase(Long planId, String name, Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT t FROM Task t WHERE t.id = :id")
    Optional<Task> findByIdForUpdate(@Param("id") Long id);

    long countByPlan_Project_Id(Long projectId);

    @Query("""
        SELECT SUM(t.plannedCost)
        FROM Task t
        WHERE t.plan.id = :planId
        """)
    BigDecimal sumPlannedCostByPlanId(@Param("planId") Long planId);
}
