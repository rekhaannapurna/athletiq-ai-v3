package com.athletiq.repository;

import com.athletiq.entity.AiEvaluationRun;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface AiEvaluationRunRepository extends JpaRepository<AiEvaluationRun, Long> {
    List<AiEvaluationRun> findTop20ByOrderByExecutedAtDesc();
}
