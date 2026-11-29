package com.athletiq.repository;

import com.athletiq.entity.CoachVerification;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface CoachVerificationRepository extends JpaRepository<CoachVerification, Long> {
    List<CoachVerification> findByAnalysis_AnalysisIdOrderByVerifiedAtDesc(Long analysisId);
    List<CoachVerification> findByAthlete_AthleteIdOrderByVerifiedAtDesc(Long athleteId);
    List<CoachVerification> findByCoach_CoachIdOrderByVerifiedAtDesc(Long coachId);
}
