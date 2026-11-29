package com.athletiq.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "performance_metrics")
public class PerformanceMetric {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "metric_id")
    private Long metricId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "analysis_id", nullable = false)
    private Analysis analysis;

    @Column(name = "metric_name", nullable = false, length = 100)
    private String metricName;

    @Column(name = "metric_label", nullable = false, length = 150)
    private String metricLabel;

    @Column(name = "metric_value", precision = 12, scale = 4)
    private BigDecimal metricValue;

    @Column(name = "unit", nullable = false, length = 30)
    private String unit;

    @Column(name = "confidence", precision = 6, scale = 4)
    private BigDecimal confidence;

    @Column(name = "sample_size", nullable = false)
    private Integer sampleSize = 0;

    @Column(name = "is_reliable", nullable = false)
    private Boolean isReliable = false;

    @Column(name = "formula_ref", length = 255)
    private String formulaRef;

    public Long getMetricId() { return metricId; }
    public void setMetricId(Long metricId) { this.metricId = metricId; }
    public Analysis getAnalysis() { return analysis; }
    public void setAnalysis(Analysis analysis) { this.analysis = analysis; }
    public String getMetricName() { return metricName; }
    public void setMetricName(String metricName) { this.metricName = metricName; }
    public String getMetricLabel() { return metricLabel; }
    public void setMetricLabel(String metricLabel) { this.metricLabel = metricLabel; }
    public BigDecimal getMetricValue() { return metricValue; }
    public void setMetricValue(BigDecimal metricValue) { this.metricValue = metricValue; }
    public String getUnit() { return unit; }
    public void setUnit(String unit) { this.unit = unit; }
    public BigDecimal getConfidence() { return confidence; }
    public void setConfidence(BigDecimal confidence) { this.confidence = confidence; }
    public Integer getSampleSize() { return sampleSize; }
    public void setSampleSize(Integer sampleSize) { this.sampleSize = sampleSize; }
    public Boolean getIsReliable() { return isReliable; }
    public void setIsReliable(Boolean reliable) { isReliable = reliable; }
    public String getFormulaRef() { return formulaRef; }
    public void setFormulaRef(String formulaRef) { this.formulaRef = formulaRef; }
}
