package com.athletiq.repository;

import com.athletiq.entity.CoachFeedback;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface CoachFeedbackRepository extends JpaRepository<CoachFeedback, Long> {
    List<CoachFeedback> findByAnalysis_AnalysisIdOrderByCreatedAtDesc(Long analysisId);
    List<CoachFeedback> findByAthlete_AthleteIdOrderByCreatedAtDesc(Long athleteId);
    List<CoachFeedback> findByCoach_CoachIdOrderByCreatedAtDesc(Long coachId);
}
