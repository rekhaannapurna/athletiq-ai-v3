package com.athletiq.repository;

import com.athletiq.entity.AthleteDrillProgress;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface AthleteDrillProgressRepository extends JpaRepository<AthleteDrillProgress, Long> {
    List<AthleteDrillProgress> findByAthlete_AthleteIdOrderByPracticeDateDescLoggedAtDesc(Long athleteId);
    List<AthleteDrillProgress> findByExperiment_ExperimentIdOrderByLoggedAtDesc(Long experimentId);
}
