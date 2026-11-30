package com.example.portfolioapi.repository;

import com.example.portfolioapi.entity.TaskProgress;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface TaskProgressRepository extends JpaRepository<TaskProgress, Long>, JpaSpecificationExecutor<TaskProgress> {

    List<TaskProgress> findByTaskIdOrderByReportDateAsc(Long taskId);

    Optional<TaskProgress> findByTaskIdAndReportDate(Long taskId, LocalDate reportDate);

    Optional<TaskProgress> findFirstByTaskIdAndReportDateLessThanEqualOrderByReportDateDesc(
            Long taskId,
            LocalDate reportDate
    );

    @Query("""
        SELECT progress
        FROM TaskProgress progress
        WHERE progress.task.plan.project.id = :projectId
          AND progress.reportDate = (
              SELECT MAX(latest.reportDate)
              FROM TaskProgress latest
              WHERE latest.task.id = progress.task.id
          )
        """)
    List<TaskProgress> findLatestByProjectId(@Param("projectId") Long projectId);

    @Query("""
        SELECT progress
        FROM TaskProgress progress
        WHERE progress.task.plan.project.id = :projectId
          AND progress.reportDate = (
              SELECT MAX(latest.reportDate)
              FROM TaskProgress latest
              WHERE latest.task.id = progress.task.id
                AND latest.reportDate <= :reportDate
          )
        """)
    List<TaskProgress> findLatestByProjectIdAndReportDate(
            @Param("projectId") Long projectId,
            @Param("reportDate") LocalDate reportDate
    );
}
