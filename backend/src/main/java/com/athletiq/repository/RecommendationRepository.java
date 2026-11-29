package com.athletiq.repository;

import com.athletiq.entity.Recommendation;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface RecommendationRepository extends JpaRepository<Recommendation, Long> {
    List<Recommendation> findByAnalysis_AnalysisId(Long analysisId);
    void deleteByAnalysis_AnalysisId(Long analysisId);
}
