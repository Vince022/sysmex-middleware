package com.gpha.middleware.repository;

import com.gpha.middleware.entity.AnalysisOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface AnalysisOrderRepository extends JpaRepository<AnalysisOrder, Long> {
    Optional<AnalysisOrder> findBySampleId(String sampleId);
    List<AnalysisOrder> findByReceivedAtBetween(LocalDateTime start, LocalDateTime end);
}
