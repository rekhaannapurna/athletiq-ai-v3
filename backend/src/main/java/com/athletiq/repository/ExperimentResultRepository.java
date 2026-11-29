package com.athletiq.repository;

import com.athletiq.entity.ExperimentResult;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface ExperimentResultRepository extends JpaRepository<ExperimentResult, Long> {
    Optional<ExperimentResult> findByExperiment_ExperimentId(Long experimentId);
}
