package com.athletiq.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "ai_evaluation_runs")
public class AiEvaluationRun {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "eval_run_id")
    private Long evalRunId;

    @Column(name = "dataset_name", nullable = false, length = 200)
    private String datasetName;

    @Column(name = "joint_angle_mae_deg", precision = 10, scale = 6)
    private BigDecimal jointAngleMaeDeg;

    @Column(name = "video_sample_count", nullable = false)
    private Integer videoSampleCount = 0;

    @Column(name = "processing_success_rate", precision = 6, scale = 4)
    private BigDecimal processingSuccessRate;

    @Column(name = "failure_rate", precision = 6, scale = 4)
    private BigDecimal failureRate;

    @Column(name = "results_json", nullable = false, columnDefinition = "TEXT")
    private String resultsJson;

    @Column(name = "executed_at", nullable = false)
    private LocalDateTime executedAt;

    @PrePersist
    public void prePersist() {
        if (executedAt == null) executedAt = LocalDateTime.now();
    }

    public Long getEvalRunId() { return evalRunId; }
    public void setEvalRunId(Long evalRunId) { this.evalRunId = evalRunId; }
    public String getDatasetName() { return datasetName; }
    public void setDatasetName(String datasetName) { this.datasetName = datasetName; }
    public BigDecimal getJointAngleMaeDeg() { return jointAngleMaeDeg; }
    public void setJointAngleMaeDeg(BigDecimal jointAngleMaeDeg) { this.jointAngleMaeDeg = jointAngleMaeDeg; }
    public Integer getVideoSampleCount() { return videoSampleCount; }
    public void setVideoSampleCount(Integer videoSampleCount) { this.videoSampleCount = videoSampleCount; }
    public BigDecimal getProcessingSuccessRate() { return processingSuccessRate; }
    public void setProcessingSuccessRate(BigDecimal processingSuccessRate) { this.processingSuccessRate = processingSuccessRate; }
    public BigDecimal getFailureRate() { return failureRate; }
    public void setFailureRate(BigDecimal failureRate) { this.failureRate = failureRate; }
    public String getResultsJson() { return resultsJson; }
    public void setResultsJson(String resultsJson) { this.resultsJson = resultsJson; }
    public LocalDateTime getExecutedAt() { return executedAt; }
    public void setExecutedAt(LocalDateTime executedAt) { this.executedAt = executedAt; }
}
