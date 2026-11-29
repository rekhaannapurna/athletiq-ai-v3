package com.athletiq.repository;

import com.athletiq.entity.ExperimentFocusArea;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ExperimentFocusAreaRepository extends JpaRepository<ExperimentFocusArea, Long> {
    List<ExperimentFocusArea> findByIsActiveTrue();
    Optional<ExperimentFocusArea> findByFocusAreaKey(String focusAreaKey);
}
