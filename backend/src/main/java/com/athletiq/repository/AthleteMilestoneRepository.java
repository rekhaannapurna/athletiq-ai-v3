package com.athletiq.repository;

import com.athletiq.entity.AthleteMilestone;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface AthleteMilestoneRepository extends JpaRepository<AthleteMilestone, Long> {
    List<AthleteMilestone> findByAthlete_AthleteIdOrderByOccurredAtDesc(Long athleteId);
}
