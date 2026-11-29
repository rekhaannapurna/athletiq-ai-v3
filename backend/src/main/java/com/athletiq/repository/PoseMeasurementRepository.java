package com.athletiq.repository;

import com.athletiq.entity.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface PoseMeasurementRepository extends JpaRepository<PoseMeasurement, Long> {
    List<PoseMeasurement> findByAnalysis_AnalysisIdOrderByFrameNumberAsc(Long analysisId);
    List<PoseMeasurement> findByAnalysis_AnalysisIdAndFrameNumber(Long analysisId, Integer frameNumber);
    void deleteByAnalysis_AnalysisId(Long analysisId);
}
