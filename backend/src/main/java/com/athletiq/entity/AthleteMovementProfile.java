package com.athletiq.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "athlete_movement_profiles")
public class AthleteMovementProfile {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "profile_id")
    private Long profileId;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "athlete_id", nullable = false, unique = true)
    private AthleteProfile athlete;

    @Column(name = "completed_sessions", nullable = false)
    private Integer completedSessions = 0;

    @Column(name = "overall_consistency_score", precision = 6, scale = 2)
    private BigDecimal overallConsistencyScore;

    @Column(name = "signature_json", columnDefinition = "TEXT")
    private String signatureJson;

    @Column(name = "observed_patterns_json", columnDefinition = "TEXT")
    private String observedPatternsJson;

    @Column(name = "disclaimer_text", nullable = false, columnDefinition = "TEXT")
    private String disclaimerText;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist @PreUpdate
    public void touch() {
        updatedAt = LocalDateTime.now();
    }

    public Long getProfileId() { return profileId; }
    public void setProfileId(Long profileId) { this.profileId = profileId; }
    public AthleteProfile getAthlete() { return athlete; }
    public void setAthlete(AthleteProfile athlete) { this.athlete = athlete; }
    public Integer getCompletedSessions() { return completedSessions; }
    public void setCompletedSessions(Integer completedSessions) { this.completedSessions = completedSessions; }
    public BigDecimal getOverallConsistencyScore() { return overallConsistencyScore; }
    public void setOverallConsistencyScore(BigDecimal overallConsistencyScore) { this.overallConsistencyScore = overallConsistencyScore; }
    public String getSignatureJson() { return signatureJson; }
    public void setSignatureJson(String signatureJson) { this.signatureJson = signatureJson; }
    public String getObservedPatternsJson() { return observedPatternsJson; }
    public void setObservedPatternsJson(String observedPatternsJson) { this.observedPatternsJson = observedPatternsJson; }
    public String getDisclaimerText() { return disclaimerText; }
    public void setDisclaimerText(String disclaimerText) { this.disclaimerText = disclaimerText; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
