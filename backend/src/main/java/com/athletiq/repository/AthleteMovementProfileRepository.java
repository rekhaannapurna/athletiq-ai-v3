package com.athletiq.repository;

import com.athletiq.entity.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface AthleteMovementProfileRepository extends JpaRepository<AthleteMovementProfile, Long> {
    Optional<AthleteMovementProfile> findByAthlete_AthleteId(Long athleteId);
}
