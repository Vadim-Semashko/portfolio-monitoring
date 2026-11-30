package com.example.portfolioapi.repository;

import com.example.portfolioapi.entity.EarnedValueCalculation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface EarnedValueCalculationRepository extends JpaRepository<EarnedValueCalculation, Long>,
        JpaSpecificationExecutor<EarnedValueCalculation> {

    Optional<EarnedValueCalculation> findByProjectIdAndReportDate(Long projectId, LocalDate reportDate);

    List<EarnedValueCalculation> findByProjectIdInAndReportDate(Collection<Long> projectIds, LocalDate reportDate);

    List<EarnedValueCalculation> findByProjectIdAndReportDateBetweenOrderByReportDateAsc(
            Long projectId, LocalDate fromDate, LocalDate toDate
    );

    List<EarnedValueCalculation> findByProjectIdInAndReportDateBetween(
            Collection<Long> projectIds, LocalDate fromDate, LocalDate toDate
    );

    List<EarnedValueCalculation> findByProjectIdOrderByReportDateDesc(Long projectId);

    Optional<EarnedValueCalculation> findFirstByProjectIdOrderByReportDateDesc(Long projectId);
}
