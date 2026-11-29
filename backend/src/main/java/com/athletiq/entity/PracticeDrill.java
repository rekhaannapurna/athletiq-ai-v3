package com.athletiq.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "practice_drills")
public class PracticeDrill {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "drill_id")
    private Long drillId;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "focus_area_id", nullable = false)
    private ExperimentFocusArea focusArea;

    @Column(name = "drill_key", nullable = false, unique = true, length = 100)
    private String drillKey;

    @Column(name = "name", nullable = false, length = 160)
    private String name;

    @Column(name = "description", nullable = false, columnDefinition = "TEXT")
    private String description;

    @Column(name = "sets", nullable = false)
    private Integer sets;

    @Column(name = "repetitions", nullable = false)
    private Integer repetitions;

    @Column(name = "duration_minutes", nullable = false)
    private Integer durationMinutes;

    @Column(name = "completion_criteria", nullable = false, columnDefinition = "TEXT")
    private String completionCriteria;

    @Column(name = "linked_metric_name", nullable = false, length = 100)
    private String linkedMetricName;

    @Column(name = "is_verified", nullable = false)
    private Boolean isVerified = true;

    public Long getDrillId() { return drillId; }
    public void setDrillId(Long drillId) { this.drillId = drillId; }
    public ExperimentFocusArea getFocusArea() { return focusArea; }
    public void setFocusArea(ExperimentFocusArea focusArea) { this.focusArea = focusArea; }
    public String getDrillKey() { return drillKey; }
    public void setDrillKey(String drillKey) { this.drillKey = drillKey; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public Integer getSets() { return sets; }
    public void setSets(Integer sets) { this.sets = sets; }
    public Integer getRepetitions() { return repetitions; }
    public void setRepetitions(Integer repetitions) { this.repetitions = repetitions; }
    public Integer getDurationMinutes() { return durationMinutes; }
    public void setDurationMinutes(Integer durationMinutes) { this.durationMinutes = durationMinutes; }
    public String getCompletionCriteria() { return completionCriteria; }
    public void setCompletionCriteria(String completionCriteria) { this.completionCriteria = completionCriteria; }
    public String getLinkedMetricName() { return linkedMetricName; }
    public void setLinkedMetricName(String linkedMetricName) { this.linkedMetricName = linkedMetricName; }
    public Boolean getIsVerified() { return isVerified; }
    public void setIsVerified(Boolean verified) { isVerified = verified; }
}
