package com.athletiq.repository;

import com.athletiq.entity.RecoveryAssessment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface RecoveryAssessmentRepository extends JpaRepository<RecoveryAssessment, Long> {
    Optional<RecoveryAssessment> findTopByAthlete_AthleteIdOrderByAssessedAtDesc(Long athleteId);
}
