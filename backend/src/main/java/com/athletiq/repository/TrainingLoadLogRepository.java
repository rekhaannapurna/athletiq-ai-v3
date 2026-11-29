package com.athletiq.repository;

import com.athletiq.entity.TrainingLoadLog;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.List;

public interface TrainingLoadLogRepository extends JpaRepository<TrainingLoadLog, Long> {
    List<TrainingLoadLog> findByAthlete_AthleteIdAndSessionDateGreaterThanEqualOrderBySessionDateDescLoggedAtDesc(Long athleteId, LocalDate since);
    List<TrainingLoadLog> findByAthlete_AthleteIdOrderBySessionDateDescLoggedAtDesc(Long athleteId);
}
