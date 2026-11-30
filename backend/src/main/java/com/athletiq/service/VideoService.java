package com.athletiq.service;

import com.athletiq.entity.AthleteProfile;
import com.athletiq.entity.Video;
import com.athletiq.exception.ApiException;
import com.athletiq.repository.AthleteProfileRepository;
import com.athletiq.repository.VideoRepository;
import com.athletiq.security.AccessGuard;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class VideoService {

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("mp4", "mov");

    private final StorageService storageService;
    private final VideoRepository videoRepository;
    private final AthleteProfileRepository athleteProfileRepository;
    private final AccessGuard accessGuard;
    private final AiClientService aiClientService;
    private final NotificationService notificationService;
    private final ObjectMapper objectMapper;

    public VideoService(
            StorageService storageService,
            VideoRepository videoRepository,
            AthleteProfileRepository athleteProfileRepository,
            AccessGuard accessGuard,
            AiClientService aiClientService,
            NotificationService notificationService,
            ObjectMapper objectMapper
    ) {
        this.storageService = storageService;
        this.videoRepository = videoRepository;
        this.athleteProfileRepository = athleteProfileRepository;
        this.accessGuard = accessGuard;
        this.aiClientService = aiClientService;
        this.notificationService = notificationService;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public Map<String, Object> uploadVideo(MultipartFile file, boolean consentAccepted) {
        if (!consentAccepted) {
            throw new ApiException(400, "Explicit video-processing consent is required before uploading.");
        }
        if (file == null || file.isEmpty()) {
            throw new ApiException(400, "Uploaded file is empty.");
        }

        String originalName = Optional.ofNullable(file.getOriginalFilename()).orElse("video.mp4");
        String ext = getExtension(originalName);
        if (!ALLOWED_EXTENSIONS.contains(ext)) {
            throw new ApiException(400, "Unsupported video format. Allowed formats: MP4, MOV.");
        }

        AthleteProfile athlete = accessGuard.currentAthlete();
        if (!Boolean.TRUE.equals(athlete.getConsentGiven())) {
            athlete.setConsentGiven(true);
            athlete.setConsentTimestamp(LocalDateTime.now());
            athleteProfileRepository.save(athlete);
        }

        StorageService.StoredVideo stored = storageService.storeUploadedVideo(athlete.getAthleteId(), ext, file);

        Video video = new Video();
        video.setAthlete(athlete);
        video.setFileName(originalName);
        video.setFilePath(stored.filePath());
        video.setStorageProvider(stored.provider());
        video.setStorageBucket(stored.bucket());
        video.setObjectKey(stored.objectKey());
        video.setFileSize(file.getSize());
        video.setUploadStatus("UPLOADED");

        // Run Smart Camera Setup Assistant precheck when AI service is reachable
        JsonNode precheck = null;
        try {
            if ("S3".equalsIgnoreCase(stored.provider())) {
                String signedUrl = storageService.presignGetUrl(stored.objectKey(), Duration.ofMinutes(15));
                precheck = aiClientService.precheckCamera(signedUrl, true);
            } else {
                precheck = aiClientService.precheckCamera(stored.filePath(), false);
            }
            video.setResolutionWidth(precheck.path("width").asInt());
            video.setResolutionHeight(precheck.path("height").asInt());
            video.setFps(BigDecimal.valueOf(precheck.path("fps").asDouble()));
            video.setDuration(BigDecimal.valueOf(precheck.path("duration_sec").asDouble()));
            video.setOrientation(precheck.path("orientation").asText());
            video.setCameraAngle(precheck.path("estimated_camera_angle").asText());
            video.setCameraQualityJson(objectMapper.writeValueAsString(precheck));
        } catch (Exception ex) {
            // Keep video uploaded even if AI precheck is temporarily offline; precheck can be re-run
            video.setCameraQualityJson("{\"overall_status\":\"PRECHECK_UNAVAILABLE\",\"error\":\"" + ex.getMessage().replace("\"", "'") + "\"}");
        }

        video = videoRepository.save(video);
        notificationService.notify(
                athlete.getUser(),
                "Video Uploaded",
                "Video '" + originalName + "' was uploaded and validated.",
                "VIDEO_UPLOAD"
        );

        return toVideoDto(video, precheck);
    }

    public Map<String, Object> runCameraPrecheck(Long videoId) {
        Video v = getAuthorizedVideo(videoId);
        JsonNode precheck;
        if (storageService.isStoredInS3(v)) {
            String signedUrl = storageService.presignGetUrl(storageService.resolveVideoKey(v), Duration.ofMinutes(15));
            precheck = aiClientService.precheckCamera(signedUrl, true);
        } else {
            precheck = aiClientService.precheckCamera(v.getFilePath(), false);
        }
        try {
            v.setResolutionWidth(precheck.path("width").asInt());
            v.setResolutionHeight(precheck.path("height").asInt());
            v.setFps(BigDecimal.valueOf(precheck.path("fps").asDouble()));
            v.setDuration(BigDecimal.valueOf(precheck.path("duration_sec").asDouble()));
            v.setOrientation(precheck.path("orientation").asText());
            v.setCameraAngle(precheck.path("estimated_camera_angle").asText());
            v.setCameraQualityJson(objectMapper.writeValueAsString(precheck));
            videoRepository.save(v);
        } catch (Exception ignored) {}
        return toVideoDto(v, precheck);
    }

    public List<Map<String, Object>> listMyVideos(Long athleteId) {
        AthleteProfile athlete = accessGuard.resolveAuthorizedAthlete(athleteId);
        return videoRepository.findByAthlete_AthleteIdOrderByUploadedAtDesc(athlete.getAthleteId())
                .stream()
                .map(v -> toVideoDto(v, null))
                .toList();
    }

    public Map<String, Object> getVideoDetails(Long videoId) {
        Video v = getAuthorizedVideo(videoId);
        return toVideoDto(v, null);
    }

    public Optional<String> getPresignedPlaybackUrl(Long videoId, boolean annotated) {
        Video v = getAuthorizedVideo(videoId);
        if (!storageService.isStoredInS3(v)) {
            return Optional.empty();
        }
        String key = annotated ? storageService.resolveAnnotatedKey(v) : storageService.resolveVideoKey(v);
        if (key == null || key.isBlank() || !storageService.s3ObjectExists(key)) {
            throw new ApiException(404, annotated ? "Annotated video not yet generated." : "Video file not found.");
        }
        return Optional.of(storageService.presignGetUrl(key, Duration.ofMinutes(5)));
    }

    public Resource loadVideoResource(Long videoId, boolean annotated) {
        Video v = getAuthorizedVideo(videoId);
        String p = annotated ? v.getAnnotatedFilePath() : v.getFilePath();
        if (p == null || !Files.exists(Path.of(p))) {
            throw new ApiException(404, annotated ? "Annotated video not yet generated." : "Video file not found.");
        }
        return new FileSystemResource(p);
    }

    @Transactional
    public Map<String, Object> deleteVideo(Long videoId) {
        Video v = getAuthorizedVideo(videoId);
        // Only owning athlete or admin can delete
        var user = accessGuard.currentUser();
        if ("COACH".equals(user.getRole())) {
            throw new ApiException(403, "Coaches cannot delete athlete videos.");
        }
        storageService.deleteVideoAssets(v);
        videoRepository.delete(v);
        return Map.of("deletedVideoId", videoId, "message", "Video and associated analyses deleted.");
    }

    public Video getAuthorizedVideo(Long videoId) {
        Video v = videoRepository.findById(videoId)
                .orElseThrow(() -> new ApiException(404, "Video not found."));
        accessGuard.assertCanAccessAthlete(v.getAthlete().getAthleteId());
        return v;
    }

    private Map<String, Object> toVideoDto(Video v, JsonNode precheck) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("videoId", v.getVideoId());
        map.put("athleteId", v.getAthlete().getAthleteId());
        map.put("fileName", v.getFileName());
        map.put("fileSize", v.getFileSize());
        map.put("duration", v.getDuration());
        map.put("fps", v.getFps());
        map.put("resolutionWidth", v.getResolutionWidth());
        map.put("resolutionHeight", v.getResolutionHeight());
        map.put("orientation", v.getOrientation());
        map.put("cameraAngle", v.getCameraAngle());
        map.put("uploadStatus", v.getUploadStatus());
        map.put("hasAnnotatedVideo", v.getAnnotatedFilePath() != null);
        map.put("uploadedAt", v.getUploadedAt());
        if (precheck != null) {
            map.put("cameraQuality", precheck);
        } else if (v.getCameraQualityJson() != null) {
            try {
                map.put("cameraQuality", objectMapper.readTree(v.getCameraQualityJson()));
            } catch (Exception ignored) {}
        }
        return map;
    }

    private String getExtension(String filename) {
        int idx = filename.lastIndexOf('.');
        if (idx < 0 || idx == filename.length() - 1) return "";
        return filename.substring(idx + 1).toLowerCase(Locale.ROOT);
    }
}
