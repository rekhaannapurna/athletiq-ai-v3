package com.athletiq.repository;

import com.athletiq.entity.CoachAssignment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface CoachAssignmentRepository extends JpaRepository<CoachAssignment, Long> {
    List<CoachAssignment> findByCoach_CoachId(Long coachId);
    List<CoachAssignment> findByAthlete_AthleteId(Long athleteId);
    boolean existsByCoach_CoachIdAndAthlete_AthleteId(Long coachId, Long athleteId);
}
