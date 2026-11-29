package com.athletiq.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "recovery_assessments")
public class RecoveryAssessment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "assessment_id")
    private Long assessmentId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "athlete_id", nullable = false)
    private AthleteProfile athlete;

    @Column(name = "latest_analysis_id")
    private Long latestAnalysisId;

    @Column(name = "strain_level", nullable = false, length = 30)
    private String strainLevel;

    @Column(name = "acute_load_minutes", nullable = false)
    private Integer acuteLoadMinutes = 0;

    @Column(name = "avg_soreness", precision = 4, scale = 2)
    private BigDecimal avgSoreness;

    @Column(name = "avg_sleep_hours", precision = 4, scale = 2)
    private BigDecimal avgSleepHours;

    @Column(name = "indicators_json", nullable = false, columnDefinition = "TEXT")
    private String indicatorsJson;

    @Column(name = "guidance_json", nullable = false, columnDefinition = "TEXT")
    private String guidanceJson;

    @Column(name = "disclaimer_text", nullable = false, columnDefinition = "TEXT")
    private String disclaimerText;

    @Column(name = "assessed_at", nullable = false)
    private LocalDateTime assessedAt;

    @PrePersist
    public void prePersist() {
        if (assessedAt == null) assessedAt = LocalDateTime.now();
    }

    public Long getAssessmentId() { return assessmentId; }
    public void setAssessmentId(Long assessmentId) { this.assessmentId = assessmentId; }
    public AthleteProfile getAthlete() { return athlete; }
    public void setAthlete(AthleteProfile athlete) { this.athlete = athlete; }
    public Long getLatestAnalysisId() { return latestAnalysisId; }
    public void setLatestAnalysisId(Long latestAnalysisId) { this.latestAnalysisId = latestAnalysisId; }
    public String getStrainLevel() { return strainLevel; }
    public void setStrainLevel(String strainLevel) { this.strainLevel = strainLevel; }
    public Integer getAcuteLoadMinutes() { return acuteLoadMinutes; }
    public void setAcuteLoadMinutes(Integer acuteLoadMinutes) { this.acuteLoadMinutes = acuteLoadMinutes; }
    public BigDecimal getAvgSoreness() { return avgSoreness; }
    public void setAvgSoreness(BigDecimal avgSoreness) { this.avgSoreness = avgSoreness; }
    public BigDecimal getAvgSleepHours() { return avgSleepHours; }
    public void setAvgSleepHours(BigDecimal avgSleepHours) { this.avgSleepHours = avgSleepHours; }
    public String getIndicatorsJson() { return indicatorsJson; }
    public void setIndicatorsJson(String indicatorsJson) { this.indicatorsJson = indicatorsJson; }
    public String getGuidanceJson() { return guidanceJson; }
    public void setGuidanceJson(String guidanceJson) { this.guidanceJson = guidanceJson; }
    public String getDisclaimerText() { return disclaimerText; }
    public void setDisclaimerText(String disclaimerText) { this.disclaimerText = disclaimerText; }
    public LocalDateTime getAssessedAt() { return assessedAt; }
    public void setAssessedAt(LocalDateTime assessedAt) { this.assessedAt = assessedAt; }
}
