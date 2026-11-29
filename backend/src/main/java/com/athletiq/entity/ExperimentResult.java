package com.athletiq.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "experiment_results")
public class ExperimentResult {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "result_id")
    private Long resultId;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "experiment_id", nullable = false, unique = true)
    private PracticeExperiment experiment;

    @Column(name = "outcome", nullable = false, length = 60)
    private String outcome;

    @Column(name = "target_metric_name", nullable = false, length = 100)
    private String targetMetricName;

    @Column(name = "baseline_value", precision = 12, scale = 4)
    private BigDecimal baselineValue;

    @Column(name = "followup_value", precision = 12, scale = 4)
    private BigDecimal followupValue;

    @Column(name = "absolute_difference", precision = 12, scale = 4)
    private BigDecimal absoluteDifference;

    @Column(name = "percentage_difference", precision = 10, scale = 2)
    private BigDecimal percentageDifference;

    @Column(name = "baseline_confidence", precision = 6, scale = 4)
    private BigDecimal baselineConfidence;

    @Column(name = "followup_confidence", precision = 6, scale = 4)
    private BigDecimal followupConfidence;

    @Column(name = "is_comparable", nullable = false)
    private Boolean isComparable;

    @Column(name = "comparability_notes", columnDefinition = "TEXT")
    private String comparabilityNotes;

    @Column(name = "quality_differences_text", columnDefinition = "TEXT")
    private String qualityDifferencesText;

    @Column(name = "comparison_snapshot_json", nullable = false, columnDefinition = "TEXT")
    private String comparisonSnapshotJson;

    @Column(name = "summary", nullable = false, columnDefinition = "TEXT")
    private String summary;

    @Column(name = "evaluated_at", nullable = false)
    private LocalDateTime evaluatedAt;

    @PrePersist
    public void prePersist() {
        if (evaluatedAt == null) evaluatedAt = LocalDateTime.now();
    }

    public Long getResultId() { return resultId; }
    public void setResultId(Long resultId) { this.resultId = resultId; }
    public PracticeExperiment getExperiment() { return experiment; }
    public void setExperiment(PracticeExperiment experiment) { this.experiment = experiment; }
    public String getOutcome() { return outcome; }
    public void setOutcome(String outcome) { this.outcome = outcome; }
    public String getTargetMetricName() { return targetMetricName; }
    public void setTargetMetricName(String targetMetricName) { this.targetMetricName = targetMetricName; }
    public BigDecimal getBaselineValue() { return baselineValue; }
    public void setBaselineValue(BigDecimal baselineValue) { this.baselineValue = baselineValue; }
    public BigDecimal getFollowupValue() { return followupValue; }
    public void setFollowupValue(BigDecimal followupValue) { this.followupValue = followupValue; }
    public BigDecimal getAbsoluteDifference() { return absoluteDifference; }
    public void setAbsoluteDifference(BigDecimal absoluteDifference) { this.absoluteDifference = absoluteDifference; }
    public BigDecimal getPercentageDifference() { return percentageDifference; }
    public void setPercentageDifference(BigDecimal percentageDifference) { this.percentageDifference = percentageDifference; }
    public BigDecimal getBaselineConfidence() { return baselineConfidence; }
    public void setBaselineConfidence(BigDecimal baselineConfidence) { this.baselineConfidence = baselineConfidence; }
    public BigDecimal getFollowupConfidence() { return followupConfidence; }
    public void setFollowupConfidence(BigDecimal followupConfidence) { this.followupConfidence = followupConfidence; }
    public Boolean getIsComparable() { return isComparable; }
    public void setIsComparable(Boolean comparable) { isComparable = comparable; }
    public String getComparabilityNotes() { return comparabilityNotes; }
    public void setComparabilityNotes(String comparabilityNotes) { this.comparabilityNotes = comparabilityNotes; }
    public String getQualityDifferencesText() { return qualityDifferencesText; }
    public void setQualityDifferencesText(String qualityDifferencesText) { this.qualityDifferencesText = qualityDifferencesText; }
    public String getComparisonSnapshotJson() { return comparisonSnapshotJson; }
    public void setComparisonSnapshotJson(String comparisonSnapshotJson) { this.comparisonSnapshotJson = comparisonSnapshotJson; }
    public String getSummary() { return summary; }
    public void setSummary(String summary) { this.summary = summary; }
    public LocalDateTime getEvaluatedAt() { return evaluatedAt; }
    public void setEvaluatedAt(LocalDateTime evaluatedAt) { this.evaluatedAt = evaluatedAt; }
}
