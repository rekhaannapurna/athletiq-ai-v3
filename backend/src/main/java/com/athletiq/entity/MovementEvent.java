package com.athletiq.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "movement_events")
public class MovementEvent {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "event_id")
    private Long eventId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "analysis_id", nullable = false)
    private Analysis analysis;

    @Column(name = "event_type", nullable = false, length = 60)
    private String eventType;

    @Column(name = "label", nullable = false, length = 150)
    private String label;

    @Column(name = "frame_number", nullable = false)
    private Integer frameNumber;

    @Column(name = "timestamp_sec", nullable = false, precision = 10, scale = 3)
    private BigDecimal timestampSec;

    @Column(name = "description", nullable = false, columnDefinition = "TEXT")
    private String description;

    @Column(name = "confidence", precision = 6, scale = 4)
    private BigDecimal confidence;

    public Long getEventId() { return eventId; }
    public void setEventId(Long eventId) { this.eventId = eventId; }
    public Analysis getAnalysis() { return analysis; }
    public void setAnalysis(Analysis analysis) { this.analysis = analysis; }
    public String getEventType() { return eventType; }
    public void setEventType(String eventType) { this.eventType = eventType; }
    public String getLabel() { return label; }
    public void setLabel(String label) { this.label = label; }
    public Integer getFrameNumber() { return frameNumber; }
    public void setFrameNumber(Integer frameNumber) { this.frameNumber = frameNumber; }
    public BigDecimal getTimestampSec() { return timestampSec; }
    public void setTimestampSec(BigDecimal timestampSec) { this.timestampSec = timestampSec; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public BigDecimal getConfidence() { return confidence; }
    public void setConfidence(BigDecimal confidence) { this.confidence = confidence; }
}
