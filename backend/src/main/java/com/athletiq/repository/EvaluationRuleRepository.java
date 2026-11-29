package com.athletiq.repository;

import com.athletiq.entity.EvaluationRule;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface EvaluationRuleRepository extends JpaRepository<EvaluationRule, Long> {
    List<EvaluationRule> findByActivity_ActivityIdAndIsActiveTrue(Long activityId);
    List<EvaluationRule> findByActivity_ActivityId(Long activityId);
}
