package com.athletiq.repository;

import com.athletiq.entity.PracticeExperiment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface PracticeExperimentRepository extends JpaRepository<PracticeExperiment, Long> {
    List<PracticeExperiment> findByAthlete_AthleteIdOrderByCreatedAtDesc(Long athleteId);
}
