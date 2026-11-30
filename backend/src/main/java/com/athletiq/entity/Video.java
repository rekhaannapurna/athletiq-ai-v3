package com.athletiq.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "videos")
public class Video {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "video_id")
    private Long videoId;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "athlete_id", nullable = false)
    private AthleteProfile athlete;

    @Column(name = "file_name", nullable = false, length = 255)
    private String fileName;

    @Column(name = "file_path", nullable = false, length = 500)
    private String filePath;

    @Column(name = "annotated_file_path", length = 500)
    private String annotatedFilePath;

    @Column(name = "file_size", nullable = false)
    private Long fileSize;

    @Column(name = "duration", precision = 10, scale = 2)
    private BigDecimal duration;

    @Column(name = "fps", precision = 8, scale = 2)
    private BigDecimal fps;

    @Column(name = "resolution_width")
    private Integer resolutionWidth;

    @Column(name = "resolution_height")
    private Integer resolutionHeight;

    @Column(name = "orientation", length = 30)
    private String orientation;

    @Column(name = "camera_angle", length = 40)
    private String cameraAngle;

    @Column(name = "camera_quality_json", columnDefinition = "TEXT")
    private String cameraQualityJson;

    @Column(name = "upload_status", nullable = false, length = 30)
    private String uploadStatus;

    @Column(name = "storage_provider", nullable = false, length = 20)
    private String storageProvider = "LOCAL";

    @Column(name = "storage_bucket", length = 120)
    private String storageBucket;

    @Column(name = "object_key", length = 500)
    private String objectKey;

    @Column(name = "annotated_object_key", length = 500)
    private String annotatedObjectKey;

    @Column(name = "report_object_key", length = 500)
    private String reportObjectKey;

    @Column(name = "uploaded_at", nullable = false)
    private LocalDateTime uploadedAt;

    @PrePersist
    public void prePersist() {
        if (uploadedAt == null) uploadedAt = LocalDateTime.now();
        if (storageProvider == null || storageProvider.isBlank()) storageProvider = "LOCAL";
    }

    public Long getVideoId() { return videoId; }
    public void setVideoId(Long videoId) { this.videoId = videoId; }
    public AthleteProfile getAthlete() { return athlete; }
    public void setAthlete(AthleteProfile athlete) { this.athlete = athlete; }
    public String getFileName() { return fileName; }
    public void setFileName(String fileName) { this.fileName = fileName; }
    public String getFilePath() { return filePath; }
    public void setFilePath(String filePath) { this.filePath = filePath; }
    public String getAnnotatedFilePath() { return annotatedFilePath; }
    public void setAnnotatedFilePath(String annotatedFilePath) { this.annotatedFilePath = annotatedFilePath; }
    public Long getFileSize() { return fileSize; }
    public void setFileSize(Long fileSize) { this.fileSize = fileSize; }
    public BigDecimal getDuration() { return duration; }
    public void setDuration(BigDecimal duration) { this.duration = duration; }
    public BigDecimal getFps() { return fps; }
    public void setFps(BigDecimal fps) { this.fps = fps; }
    public Integer getResolutionWidth() { return resolutionWidth; }
    public void setResolutionWidth(Integer resolutionWidth) { this.resolutionWidth = resolutionWidth; }
    public Integer getResolutionHeight() { return resolutionHeight; }
    public void setResolutionHeight(Integer resolutionHeight) { this.resolutionHeight = resolutionHeight; }
    public String getOrientation() { return orientation; }
    public void setOrientation(String orientation) { this.orientation = orientation; }
    public String getCameraAngle() { return cameraAngle; }
    public void setCameraAngle(String cameraAngle) { this.cameraAngle = cameraAngle; }
    public String getCameraQualityJson() { return cameraQualityJson; }
    public void setCameraQualityJson(String cameraQualityJson) { this.cameraQualityJson = cameraQualityJson; }
    public String getUploadStatus() { return uploadStatus; }
    public void setUploadStatus(String uploadStatus) { this.uploadStatus = uploadStatus; }
    public String getStorageProvider() { return storageProvider; }
    public void setStorageProvider(String storageProvider) { this.storageProvider = storageProvider; }
    public String getStorageBucket() { return storageBucket; }
    public void setStorageBucket(String storageBucket) { this.storageBucket = storageBucket; }
    public String getObjectKey() { return objectKey; }
    public void setObjectKey(String objectKey) { this.objectKey = objectKey; }
    public String getAnnotatedObjectKey() { return annotatedObjectKey; }
    public void setAnnotatedObjectKey(String annotatedObjectKey) { this.annotatedObjectKey = annotatedObjectKey; }
    public String getReportObjectKey() { return reportObjectKey; }
    public void setReportObjectKey(String reportObjectKey) { this.reportObjectKey = reportObjectKey; }
    public LocalDateTime getUploadedAt() { return uploadedAt; }
    public void setUploadedAt(LocalDateTime uploadedAt) { this.uploadedAt = uploadedAt; }
}
