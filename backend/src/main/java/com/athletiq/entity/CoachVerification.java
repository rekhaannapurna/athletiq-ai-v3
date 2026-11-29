package com.athletiq.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "coach_verifications")
public class CoachVerification {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "verification_id")
    private Long verificationId;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "coach_id", nullable = false)
    private CoachProfile coach;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "athlete_id", nullable = false)
    private AthleteProfile athlete;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "analysis_id", nullable = false)
    private Analysis analysis;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "recommendation_id")
    private Recommendation recommendation;

    @Column(name = "ai_observation_snapshot", nullable = false, columnDefinition = "TEXT")
    private String aiObservationSnapshot;

    @Column(name = "decision", nullable = false, length = 40)
    private String decision; // CONFIRMED, NEEDS_CORRECTION, NOT_APPLICABLE, ADDITIONAL_OBSERVATION

    @Column(name = "explanation", nullable = false, columnDefinition = "TEXT")
    private String explanation;

    @Column(name = "verified_at", nullable = false)
    private LocalDateTime verifiedAt;

    @PrePersist
    public void prePersist() {
        if (verifiedAt == null) verifiedAt = LocalDateTime.now();
    }

    public Long getVerificationId() { return verificationId; }
    public void setVerificationId(Long verificationId) { this.verificationId = verificationId; }
    public CoachProfile getCoach() { return coach; }
    public void setCoach(CoachProfile coach) { this.coach = coach; }
    public AthleteProfile getAthlete() { return athlete; }
    public void setAthlete(AthleteProfile athlete) { this.athlete = athlete; }
    public Analysis getAnalysis() { return analysis; }
    public void setAnalysis(Analysis analysis) { this.analysis = analysis; }
    public Recommendation getRecommendation() { return recommendation; }
    public void setRecommendation(Recommendation recommendation) { this.recommendation = recommendation; }
    public String getAiObservationSnapshot() { return aiObservationSnapshot; }
    public void setAiObservationSnapshot(String aiObservationSnapshot) { this.aiObservationSnapshot = aiObservationSnapshot; }
    public String getDecision() { return decision; }
    public void setDecision(String decision) { this.decision = decision; }
    public String getExplanation() { return explanation; }
    public void setExplanation(String explanation) { this.explanation = explanation; }
    public LocalDateTime getVerifiedAt() { return verifiedAt; }
    public void setVerifiedAt(LocalDateTime verifiedAt) { this.verifiedAt = verifiedAt; }
}
