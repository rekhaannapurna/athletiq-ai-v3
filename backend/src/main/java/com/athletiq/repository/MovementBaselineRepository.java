package com.athletiq.repository;

import com.athletiq.entity.MovementBaseline;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface MovementBaselineRepository extends JpaRepository<MovementBaseline, Long> {
    List<MovementBaseline> findByAthlete_AthleteIdOrderByCreatedAtDesc(Long athleteId);
}
