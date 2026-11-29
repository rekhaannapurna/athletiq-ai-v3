package com.athletiq.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "practice_experiments")
public class PracticeExperiment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "experiment_id")
    private Long experimentId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "athlete_id", nullable = false)
    private AthleteProfile athlete;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "baseline_id", nullable = false)
    private MovementBaseline baseline;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "focus_area_id", nullable = false)
    private ExperimentFocusArea focusArea;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "followup_analysis_id")
    private Analysis followupAnalysis;

    @Column(name = "title", nullable = false, length = 200)
    private String title;

    @Column(name = "practice_objective", nullable = false, columnDefinition = "TEXT")
    private String practiceObjective;

    @Column(name = "target_measurement", nullable = false, length = 120)
    private String targetMeasurement;

    @Column(name = "completion_criteria", nullable = false, columnDefinition = "TEXT")
    private String completionCriteria;

    @Column(name = "target_duration_days", nullable = false)
    private Integer targetDurationDays = 14;

    @Column(name = "status", nullable = false, length = 40)
    private String status; // IN_PROGRESS, AWAITING_FOLLOWUP, EVALUATED

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    public void prePersist() {
        LocalDateTime now = LocalDateTime.now();
        if (createdAt == null) createdAt = now;
        if (updatedAt == null) updatedAt = now;
    }

    @PreUpdate
    public void preUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public Long getExperimentId() { return experimentId; }
    public void setExperimentId(Long experimentId) { this.experimentId = experimentId; }
    public AthleteProfile getAthlete() { return athlete; }
    public void setAthlete(AthleteProfile athlete) { this.athlete = athlete; }
    public MovementBaseline getBaseline() { return baseline; }
    public void setBaseline(MovementBaseline baseline) { this.baseline = baseline; }
    public ExperimentFocusArea getFocusArea() { return focusArea; }
    public void setFocusArea(ExperimentFocusArea focusArea) { this.focusArea = focusArea; }
    public Analysis getFollowupAnalysis() { return followupAnalysis; }
    public void setFollowupAnalysis(Analysis followupAnalysis) { this.followupAnalysis = followupAnalysis; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getPracticeObjective() { return practiceObjective; }
    public void setPracticeObjective(String practiceObjective) { this.practiceObjective = practiceObjective; }
    public String getTargetMeasurement() { return targetMeasurement; }
    public void setTargetMeasurement(String targetMeasurement) { this.targetMeasurement = targetMeasurement; }
    public String getCompletionCriteria() { return completionCriteria; }
    public void setCompletionCriteria(String completionCriteria) { this.completionCriteria = completionCriteria; }
    public Integer getTargetDurationDays() { return targetDurationDays; }
    public void setTargetDurationDays(Integer targetDurationDays) { this.targetDurationDays = targetDurationDays; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
