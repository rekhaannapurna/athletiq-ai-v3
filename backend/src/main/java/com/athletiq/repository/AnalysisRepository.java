package com.athletiq.repository;

import com.athletiq.entity.Analysis;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface AnalysisRepository extends JpaRepository<Analysis, Long> {
    List<Analysis> findByVideo_Athlete_AthleteIdOrderByCreatedAtDesc(Long athleteId);
    List<Analysis> findByVideo_Athlete_AthleteIdAndStatusOrderByCreatedAtDesc(Long athleteId, String status);
    List<Analysis> findByVideo_VideoIdAndStatusIn(Long videoId, List<String> statuses);
    List<Analysis> findTop30ByOrderByCreatedAtDesc();
    long countByStatus(String status);
}
