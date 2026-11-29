package com.athletiq.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "experiment_focus_areas")
public class ExperimentFocusArea {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "focus_area_id")
    private Long focusAreaId;

    @Column(name = "focus_area_key", nullable = false, unique = true, length = 100)
    private String focusAreaKey;

    @Column(name = "title", nullable = false, length = 150)
    private String title;

    @Column(name = "description", nullable = false, columnDefinition = "TEXT")
    private String description;

    @Column(name = "target_metric_name", nullable = false, length = 100)
    private String targetMetricName;

    @Column(name = "practice_objective", nullable = false, columnDefinition = "TEXT")
    private String practiceObjective;

    @Column(name = "is_active", nullable = false)
    private Boolean isActive = true;

    public Long getFocusAreaId() { return focusAreaId; }
    public void setFocusAreaId(Long focusAreaId) { this.focusAreaId = focusAreaId; }
    public String getFocusAreaKey() { return focusAreaKey; }
    public void setFocusAreaKey(String focusAreaKey) { this.focusAreaKey = focusAreaKey; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getTargetMetricName() { return targetMetricName; }
    public void setTargetMetricName(String targetMetricName) { this.targetMetricName = targetMetricName; }
    public String getPracticeObjective() { return practiceObjective; }
    public void setPracticeObjective(String practiceObjective) { this.practiceObjective = practiceObjective; }
    public Boolean getIsActive() { return isActive; }
    public void setIsActive(Boolean active) { isActive = active; }
}
