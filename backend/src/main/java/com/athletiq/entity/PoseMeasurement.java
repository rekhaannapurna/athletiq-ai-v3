package com.athletiq.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "pose_measurements")
public class PoseMeasurement {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "measurement_id")
    private Long measurementId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "analysis_id", nullable = false)
    private Analysis analysis;

    @Column(name = "frame_number", nullable = false)
    private Integer frameNumber;

    @Column(name = "timestamp_sec", nullable = false, precision = 10, scale = 3)
    private BigDecimal timestampSec;

    @Column(name = "landmark_name", nullable = false, length = 100)
    private String landmarkName;

    @Column(name = "x_coordinate")
    private Float xCoordinate;

    @Column(name = "y_coordinate")
    private Float yCoordinate;

    @Column(name = "z_coordinate")
    private Float zCoordinate;

    @Column(name = "visibility")
    private Float visibility;

    @Column(name = "reliability_tier", nullable = false, length = 20)
    private String reliabilityTier;

    public Long getMeasurementId() { return measurementId; }
    public void setMeasurementId(Long measurementId) { this.measurementId = measurementId; }
    public Analysis getAnalysis() { return analysis; }
    public void setAnalysis(Analysis analysis) { this.analysis = analysis; }
    public Integer getFrameNumber() { return frameNumber; }
    public void setFrameNumber(Integer frameNumber) { this.frameNumber = frameNumber; }
    public BigDecimal getTimestampSec() { return timestampSec; }
    public void setTimestampSec(BigDecimal timestampSec) { this.timestampSec = timestampSec; }
    public String getLandmarkName() { return landmarkName; }
    public void setLandmarkName(String landmarkName) { this.landmarkName = landmarkName; }
    public Float getXCoordinate() { return xCoordinate; }
    public void setXCoordinate(Float xCoordinate) { this.xCoordinate = xCoordinate; }
    public Float getYCoordinate() { return yCoordinate; }
    public void setYCoordinate(Float yCoordinate) { this.yCoordinate = yCoordinate; }
    public Float getZCoordinate() { return zCoordinate; }
    public void setZCoordinate(Float zCoordinate) { this.zCoordinate = zCoordinate; }
    public Float getVisibility() { return visibility; }
    public void setVisibility(Float visibility) { this.visibility = visibility; }
    public String getReliabilityTier() { return reliabilityTier; }
    public void setReliabilityTier(String reliabilityTier) { this.reliabilityTier = reliabilityTier; }
}
