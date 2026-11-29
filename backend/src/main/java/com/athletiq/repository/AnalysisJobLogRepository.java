package com.athletiq.repository;

import com.athletiq.entity.AnalysisJobLog;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface AnalysisJobLogRepository extends JpaRepository<AnalysisJobLog, Long> {
    List<AnalysisJobLog> findByAnalysis_AnalysisIdOrderByLoggedAtDesc(Long analysisId);
    List<AnalysisJobLog> findTop30ByOrderByLoggedAtDesc();
}
