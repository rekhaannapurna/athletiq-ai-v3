package com.athletiq.repository;

import com.athletiq.entity.PerformanceMetric;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface PerformanceMetricRepository extends JpaRepository<PerformanceMetric, Long> {
    List<PerformanceMetric> findByAnalysis_AnalysisId(Long analysisId);
    void deleteByAnalysis_AnalysisId(Long analysisId);
}
