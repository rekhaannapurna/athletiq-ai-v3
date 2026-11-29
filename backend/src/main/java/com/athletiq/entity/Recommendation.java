package com.athletiq.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "recommendations")
public class Recommendation {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "recommendation_id")
    private Long recommendationId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "analysis_id", nullable = false)
    private Analysis analysis;

    @Column(name = "observation_key", nullable = false, length = 120)
    private String observationKey;

    @Column(name = "metric_name", length = 100)
    private String metricName;

    @Column(name = "observed_result", nullable = false, columnDefinition = "TEXT")
    private String observedResult;

    @Column(name = "rule_reference", columnDefinition = "TEXT")
    private String ruleReference;

    @Column(name = "recommendation_text", nullable = false, columnDefinition = "TEXT")
    private String recommendationText;

    @Column(name = "category", nullable = false, length = 100)
    private String category;

    @Column(name = "confidence", precision = 6, scale = 4)
    private BigDecimal confidence;

    @Column(name = "is_confirmed", nullable = false)
    private Boolean isConfirmed = false;

    @Column(name = "focus_area_key", length = 100)
    private String focusAreaKey;

    public Long getRecommendationId() { return recommendationId; }
    public void setRecommendationId(Long recommendationId) { this.recommendationId = recommendationId; }
    public Analysis getAnalysis() { return analysis; }
    public void setAnalysis(Analysis analysis) { this.analysis = analysis; }
    public String getObservationKey() { return observationKey; }
    public void setObservationKey(String observationKey) { this.observationKey = observationKey; }
    public String getMetricName() { return metricName; }
    public void setMetricName(String metricName) { this.metricName = metricName; }
    public String getObservedResult() { return observedResult; }
    public void setObservedResult(String observedResult) { this.observedResult = observedResult; }
    public String getRuleReference() { return ruleReference; }
    public void setRuleReference(String ruleReference) { this.ruleReference = ruleReference; }
    public String getRecommendationText() { return recommendationText; }
    public void setRecommendationText(String recommendationText) { this.recommendationText = recommendationText; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public BigDecimal getConfidence() { return confidence; }
    public void setConfidence(BigDecimal confidence) { this.confidence = confidence; }
    public Boolean getIsConfirmed() { return isConfirmed; }
    public void setIsConfirmed(Boolean confirmed) { isConfirmed = confirmed; }
    public String getFocusAreaKey() { return focusAreaKey; }
    public void setFocusAreaKey(String focusAreaKey) { this.focusAreaKey = focusAreaKey; }
}
