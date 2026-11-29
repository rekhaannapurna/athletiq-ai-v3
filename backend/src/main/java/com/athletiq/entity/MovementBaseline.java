package com.athletiq.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "movement_baselines")
public class MovementBaseline {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "baseline_id")
    private Long baselineId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "athlete_id", nullable = false)
    private AthleteProfile athlete;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "analysis_id", nullable = false)
    private Analysis analysis;

    @Column(name = "label", nullable = false, length = 150)
    private String label;

    @Column(name = "metrics_snapshot_json", nullable = false, columnDefinition = "TEXT")
    private String metricsSnapshotJson;

    @Column(name = "video_meta_snapshot_json", nullable = false, columnDefinition = "TEXT")
    private String videoMetaSnapshotJson;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @PrePersist
    public void prePersist() {
        if (createdAt == null) createdAt = LocalDateTime.now();
    }

    public Long getBaselineId() { return baselineId; }
    public void setBaselineId(Long baselineId) { this.baselineId = baselineId; }
    public AthleteProfile getAthlete() { return athlete; }
    public void setAthlete(AthleteProfile athlete) { this.athlete = athlete; }
    public Analysis getAnalysis() { return analysis; }
    public void setAnalysis(Analysis analysis) { this.analysis = analysis; }
    public String getLabel() { return label; }
    public void setLabel(String label) { this.label = label; }
    public String getMetricsSnapshotJson() { return metricsSnapshotJson; }
    public void setMetricsSnapshotJson(String metricsSnapshotJson) { this.metricsSnapshotJson = metricsSnapshotJson; }
    public String getVideoMetaSnapshotJson() { return videoMetaSnapshotJson; }
    public void setVideoMetaSnapshotJson(String videoMetaSnapshotJson) { this.videoMetaSnapshotJson = videoMetaSnapshotJson; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
