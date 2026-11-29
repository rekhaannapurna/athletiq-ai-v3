package com.athletiq.repository;

import com.athletiq.entity.MovementEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface MovementEventRepository extends JpaRepository<MovementEvent, Long> {
    List<MovementEvent> findByAnalysis_AnalysisIdOrderByFrameNumberAsc(Long analysisId);
    void deleteByAnalysis_AnalysisId(Long analysisId);
}
