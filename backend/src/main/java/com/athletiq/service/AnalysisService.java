package com.athletiq.service;

import com.athletiq.entity.*;
import com.athletiq.exception.ApiException;
import com.athletiq.repository.*;
import com.athletiq.security.AccessGuard;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.*;

@Service
public class AnalysisService {

    private final AnalysisRepository analysisRepository;
    private final VideoRepository videoRepository;
    private final ActivityRepository activityRepository;
    private final PoseMeasurementRepository poseMeasurementRepository;
    private final PerformanceMetricRepository performanceMetricRepository;
    private final RecommendationRepository recommendationRepository;
    private final MovementEventRepository movementEventRepository;
    private final CoachFeedbackRepository coachFeedbackRepository;
    private final CoachVerificationRepository coachVerificationRepository;
    private final AnalysisJobLogRepository jobLogRepository;
    private final AnalysisWorkerService workerService;
    private final AccessGuard accessGuard;
    private final ObjectMapper objectMapper;

    public AnalysisService(
            AnalysisRepository analysisRepository,
            VideoRepository videoRepository,
            ActivityRepository activityRepository,
            PoseMeasurementRepository poseMeasurementRepository,
            PerformanceMetricRepository performanceMetricRepository,
            RecommendationRepository recommendationRepository,
            MovementEventRepository movementEventRepository,
            CoachFeedbackRepository coachFeedbackRepository,
            CoachVerificationRepository coachVerificationRepository,
            AnalysisJobLogRepository jobLogRepository,
            AnalysisWorkerService workerService,
            AccessGuard accessGuard,
            ObjectMapper objectMapper
    ) {
        this.analysisRepository = analysisRepository;
        this.videoRepository = videoRepository;
        this.activityRepository = activityRepository;
        this.poseMeasurementRepository = poseMeasurementRepository;
        this.performanceMetricRepository = performanceMetricRepository;
        this.recommendationRepository = recommendationRepository;
        this.movementEventRepository = movementEventRepository;
        this.coachFeedbackRepository = coachFeedbackRepository;
        this.coachVerificationRepository = coachVerificationRepository;
        this.jobLogRepository = jobLogRepository;
        this.workerService = workerService;
        this.accessGuard = accessGuard;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public Map<String, Object> startAnalysis(Long videoId, Long activityId) {
        Video video = videoRepository.findById(videoId)
                .orElseThrow(() -> new ApiException(404, "Video not found."));
        accessGuard.assertCanAccessAthlete(video.getAthlete().getAthleteId());

        Activity activity = activityRepository.findById(activityId != null ? activityId : 1L)
                .orElseThrow(() -> new ApiException(404, "Activity not found."));
        if (!Boolean.TRUE.equals(activity.getIsImplemented())) {
            throw new ApiException(400, activity.getActivityName() + " is a future module and is not yet implemented.");
        }

        // Prevent duplicate active analysis jobs on the same video
        List<Analysis> activeJobs = analysisRepository.findByVideo_VideoIdAndStatusIn(
                videoId, List.of("QUEUED", "PROCESSING")
        );
        if (!activeJobs.isEmpty()) {
            Analysis existing = activeJobs.get(0);
            return Map.of(
                    "analysisId", existing.getAnalysisId(),
                    "status", existing.getStatus(),
                    "progressPercent", existing.getProgressPercent(),
                    "message", "An analysis job for this video is already in progress."
            );
        }

        Analysis analysis = new Analysis();
        analysis.setVideo(video);
        analysis.setActivity(activity);
        analysis.setStatus("QUEUED");
        analysis.setProgressPercent(5);
        analysis.setRetryCount(0);
        analysis = analysisRepository.save(analysis);

        AnalysisJobLog log = new AnalysisJobLog();
        log.setAnalysis(analysis);
        log.setAttemptNumber(1);
        log.setStatus("QUEUED");
        log.setMessage("Queued background AI analysis job.");
        jobLogRepository.save(log);

        final Long savedAnalysisId = analysis.getAnalysisId();
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    workerService.processAsync(savedAnalysisId);
                }
            });
        } else {
            workerService.processAsync(savedAnalysisId);
        }

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("analysisId", analysis.getAnalysisId());
        out.put("status", analysis.getStatus());
        out.put("progressPercent", analysis.getProgressPercent());
        out.put("activityName", activity.getActivityName());
        return out;
    }

    public Map<String, Object> getStatus(Long analysisId) {
        Analysis a = getAuthorizedAnalysis(analysisId);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("analysisId", a.getAnalysisId());
        out.put("videoId", a.getVideo().getVideoId());
        out.put("status", a.getStatus());
        out.put("progressPercent", a.getProgressPercent());
        out.put("retryCount", a.getRetryCount());
        out.put("errorMessage", a.getErrorMessage());
        out.put("processingTimeMs", a.getProcessingTimeMs());
        out.put("createdAt", a.getCreatedAt());
        out.put("completedAt", a.getCompletedAt());
        return out;
    }

    public Map<String, Object> getFullResults(Long analysisId) {
        Analysis a = getAuthorizedAnalysis(analysisId);
        Video v = a.getVideo();

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("analysisId", a.getAnalysisId());
        out.put("videoId", v.getVideoId());
        out.put("athleteId", v.getAthlete().getAthleteId());
        out.put("athleteName", v.getAthlete().getUser().getFullName());
        out.put("sport", a.getActivity().getSport().getSportName());
        out.put("activity", a.getActivity().getActivityName());
        out.put("status", a.getStatus());
        out.put("progressPercent", a.getProgressPercent());
        out.put("summary", a.getSummary());
        out.put("overallConfidence", a.getOverallConfidence());
        out.put("processingTimeMs", a.getProcessingTimeMs());
        out.put("createdAt", a.getCreatedAt());
        out.put("completedAt", a.getCompletedAt());
        out.put("errorMessage", a.getErrorMessage());

        out.put("videoMetadata", Map.of(
                "fileName", v.getFileName(),
                "width", Optional.ofNullable(v.getResolutionWidth()).orElse(0),
                "height", Optional.ofNullable(v.getResolutionHeight()).orElse(0),
                "fps", Optional.ofNullable(v.getFps()).orElse(java.math.BigDecimal.ZERO),
                "duration", Optional.ofNullable(v.getDuration()).orElse(java.math.BigDecimal.ZERO),
                "orientation", Optional.ofNullable(v.getOrientation()).orElse("UNKNOWN"),
                "cameraAngle", Optional.ofNullable(v.getCameraAngle()).orElse("UNCERTAIN"),
                "hasAnnotatedVideo", v.getAnnotatedFilePath() != null
        ));

        out.put("metrics", performanceMetricRepository.findByAnalysis_AnalysisId(analysisId).stream().map(m -> {
            Map<String, Object> mm = new LinkedHashMap<>();
            mm.put("metricId", m.getMetricId());
            mm.put("metricName", m.getMetricName());
            mm.put("metricLabel", m.getMetricLabel());
            mm.put("metricValue", m.getMetricValue());
            mm.put("unit", m.getUnit());
            mm.put("confidence", m.getConfidence());
            mm.put("sampleSize", m.getSampleSize());
            mm.put("isReliable", m.getIsReliable());
            mm.put("formulaRef", m.getFormulaRef());
            return mm;
        }).toList());

        out.put("observations", recommendationRepository.findByAnalysis_AnalysisId(analysisId).stream().map(r -> {
            Map<String, Object> rm = new LinkedHashMap<>();
            rm.put("recommendationId", r.getRecommendationId());
            rm.put("observationKey", r.getObservationKey());
            rm.put("metricName", r.getMetricName());
            rm.put("observedResult", r.getObservedResult());
            rm.put("ruleReference", r.getRuleReference());
            rm.put("recommendationText", r.getRecommendationText());
            rm.put("category", r.getCategory());
            rm.put("confidence", r.getConfidence());
            rm.put("isConfirmed", r.getIsConfirmed());
            rm.put("focusAreaKey", r.getFocusAreaKey());
            return rm;
        }).toList());

        out.put("movementEvents", movementEventRepository.findByAnalysis_AnalysisIdOrderByFrameNumberAsc(analysisId).stream().map(ev -> {
            Map<String, Object> em = new LinkedHashMap<>();
            em.put("eventId", ev.getEventId());
            em.put("eventType", ev.getEventType());
            em.put("label", ev.getLabel());
            em.put("frameNumber", ev.getFrameNumber());
            em.put("timestampSec", ev.getTimestampSec());
            em.put("description", ev.getDescription());
            em.put("confidence", ev.getConfidence());
            return em;
        }).toList());

        out.put("confidenceMap", buildConfidenceMapFromPose(analysisId));
        out.put("coachFeedback", coachFeedbackRepository.findByAnalysis_AnalysisIdOrderByCreatedAtDesc(analysisId).stream().map(fb -> Map.of(
                "feedbackId", fb.getFeedbackId(),
                "coachName", fb.getCoach().getUser().getFullName(),
                "feedbackText", fb.getFeedbackText(),
                "createdAt", fb.getCreatedAt()
        )).toList());
        out.put("coachVerifications", coachVerificationRepository.findByAnalysis_AnalysisIdOrderByVerifiedAtDesc(analysisId).stream().map(cv -> Map.of(
                "verificationId", cv.getVerificationId(),
                "coachName", cv.getCoach().getUser().getFullName(),
                "recommendationId", cv.getRecommendation() != null ? cv.getRecommendation().getRecommendationId() : 0L,
                "aiObservationSnapshot", cv.getAiObservationSnapshot(),
                "decision", cv.getDecision(),
                "explanation", cv.getExplanation(),
                "verifiedAt", cv.getVerifiedAt()
        )).toList());

        out.put("limitations", a.getLimitationsText() != null ? List.of(a.getLimitationsText().split("\n")) : List.of());
        if (a.getConsistencyJson() != null) {
            try { out.put("consistencyIndex", objectMapper.readTree(a.getConsistencyJson())); } catch (Exception ignored) {}
        }
        if (a.getRuleSnapshotJson() != null) {
            try { out.put("ruleSnapshot", objectMapper.readTree(a.getRuleSnapshotJson())); } catch (Exception ignored) {}
        }
        return out;
    }

    public Map<String, Object> getReplayData(Long analysisId) {
        Analysis a = getAuthorizedAnalysis(analysisId);
        List<PoseMeasurement> allPoses = poseMeasurementRepository.findByAnalysis_AnalysisIdOrderByFrameNumberAsc(analysisId);

        Map<Integer, List<PoseMeasurement>> byFrame = new TreeMap<>();
        for (PoseMeasurement pm : allPoses) {
            byFrame.computeIfAbsent(pm.getFrameNumber(), k -> new ArrayList<>()).add(pm);
        }

        List<Map<String, Object>> frames = new ArrayList<>();
        for (Map.Entry<Integer, List<PoseMeasurement>> e : byFrame.entrySet()) {
            List<PoseMeasurement> lms = e.getValue();
            Map<String, PoseMeasurement> lmMap = new HashMap<>();
            List<Map<String, Object>> lmDtos = new ArrayList<>();
            for (PoseMeasurement pm : lms) {
                lmMap.put(pm.getLandmarkName(), pm);
                Map<String, Object> ld = new LinkedHashMap<>();
                ld.put("landmarkName", pm.getLandmarkName());
                ld.put("x", pm.getXCoordinate());
                ld.put("y", pm.getYCoordinate());
                ld.put("visibility", pm.getVisibility());
                ld.put("reliabilityTier", pm.getReliabilityTier());
                lmDtos.add(ld);
            }
            Map<String, Double> angles = new LinkedHashMap<>();
            angles.put("left_knee_angle", calcAngle(lmMap.get("left_hip"), lmMap.get("left_knee"), lmMap.get("left_ankle")));
            angles.put("right_knee_angle", calcAngle(lmMap.get("right_hip"), lmMap.get("right_knee"), lmMap.get("right_ankle")));
            angles.put("left_elbow_angle", calcAngle(lmMap.get("left_shoulder"), lmMap.get("left_elbow"), lmMap.get("left_wrist")));
            angles.put("right_elbow_angle", calcAngle(lmMap.get("right_shoulder"), lmMap.get("right_elbow"), lmMap.get("right_wrist")));
            angles.put("left_hip_angle", calcAngle(lmMap.get("left_shoulder"), lmMap.get("left_hip"), lmMap.get("left_knee")));
            angles.put("right_hip_angle", calcAngle(lmMap.get("right_shoulder"), lmMap.get("right_hip"), lmMap.get("right_knee")));

            Map<String, Object> frameDto = new LinkedHashMap<>();
            frameDto.put("frameNumber", e.getKey());
            frameDto.put("timestampSec", lms.get(0).getTimestampSec());
            frameDto.put("landmarks", lmDtos);
            frameDto.put("jointAngles", angles);
            frames.add(frameDto);
        }

        List<Map<String, Object>> eventDtos = movementEventRepository
                .findByAnalysis_AnalysisIdOrderByFrameNumberAsc(analysisId)
                .stream()
                .map(ev -> {
                    Map<String, Object> em = new LinkedHashMap<>();
                    em.put("eventId", ev.getEventId());
                    em.put("eventType", ev.getEventType());
                    em.put("label", ev.getLabel());
                    em.put("frameNumber", ev.getFrameNumber());
                    em.put("timestampSec", ev.getTimestampSec());
                    em.put("description", ev.getDescription());
                    em.put("confidence", ev.getConfidence());
                    return em;
                }).toList();

        return Map.of(
                "analysisId", analysisId,
                "videoId", a.getVideo().getVideoId(),
                "fps", Optional.ofNullable(a.getVideo().getFps()).orElse(java.math.BigDecimal.valueOf(25)),
                "hasAnnotatedVideo", a.getVideo().getAnnotatedFilePath() != null,
                "movementEvents", eventDtos,
                "frames", frames
        );
    }

    public List<Map<String, Object>> getHistory(Long athleteId) {
        AthleteProfile athlete = accessGuard.resolveAuthorizedAthlete(athleteId);
        return analysisRepository.findByVideo_Athlete_AthleteIdOrderByCreatedAtDesc(athlete.getAthleteId())
                .stream()
                .map(a -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("analysisId", a.getAnalysisId());
                    m.put("videoId", a.getVideo().getVideoId());
                    m.put("fileName", a.getVideo().getFileName());
                    m.put("sport", a.getActivity().getSport().getSportName());
                    m.put("activity", a.getActivity().getActivityName());
                    m.put("status", a.getStatus());
                    m.put("progressPercent", a.getProgressPercent());
                    m.put("overallConfidence", a.getOverallConfidence());
                    m.put("summary", a.getSummary());
                    m.put("errorMessage", a.getErrorMessage());
                    m.put("createdAt", a.getCreatedAt());
                    m.put("completedAt", a.getCompletedAt());
                    m.put("metrics", performanceMetricRepository.findByAnalysis_AnalysisId(a.getAnalysisId()).stream().map(pm -> {
                        Map<String, Object> mm = new LinkedHashMap<>();
                        mm.put("metricId", pm.getMetricId());
                        mm.put("metricName", pm.getMetricName());
                        mm.put("metricLabel", pm.getMetricLabel());
                        mm.put("metricValue", pm.getMetricValue());
                        mm.put("unit", pm.getUnit());
                        mm.put("confidence", pm.getConfidence());
                        mm.put("sampleSize", pm.getSampleSize());
                        mm.put("isReliable", pm.getIsReliable());
                        return mm;
                    }).toList());
                    return m;
                }).toList();
    }

    public Analysis getAuthorizedAnalysis(Long analysisId) {
        Analysis a = analysisRepository.findById(analysisId)
                .orElseThrow(() -> new ApiException(404, "Analysis not found."));
        accessGuard.assertCanAccessAthlete(a.getVideo().getAthlete().getAthleteId());
        return a;
    }

    private List<Map<String, Object>> buildConfidenceMapFromPose(Long analysisId) {
        List<PoseMeasurement> rows = poseMeasurementRepository.findByAnalysis_AnalysisIdOrderByFrameNumberAsc(analysisId);
        Map<String, List<PoseMeasurement>> grouped = new LinkedHashMap<>();
        for (PoseMeasurement pm : rows) {
            grouped.computeIfAbsent(pm.getLandmarkName(), k -> new ArrayList<>()).add(pm);
        }
        List<Map<String, Object>> out = new ArrayList<>();
        for (Map.Entry<String, List<PoseMeasurement>> e : grouped.entrySet()) {
            List<PoseMeasurement> list = e.getValue();
            double sum = 0.0;
            int cnt = 0;
            PoseMeasurement best = null;
            for (PoseMeasurement pm : list) {
                if (pm.getVisibility() != null) {
                    sum += pm.getVisibility();
                    cnt++;
                    if (best == null || (best.getVisibility() == null) || pm.getVisibility() > best.getVisibility()) {
                        best = pm;
                    }
                }
            }
            Double avg = cnt > 0 ? Math.round((sum / cnt) * 1000.0) / 1000.0 : null;
            String tier = avg == null || avg < 0.20 ? "NOT_AVAILABLE" : avg < 0.50 ? "LOW" : avg < 0.75 ? "MEDIUM" : "HIGH";

            Map<String, Object> item = new LinkedHashMap<>();
            item.put("landmarkName", e.getKey());
            item.put("avgVisibility", avg);
            item.put("reliabilityTier", tier);
            item.put("sampleCount", cnt);
            item.put("associatedFrame", best != null ? best.getFrameNumber() : null);
            item.put("sampleX", best != null ? best.getXCoordinate() : null);
            item.put("sampleY", best != null ? best.getYCoordinate() : null);
            item.put("reliabilityExplanation", explainTier(e.getKey(), tier, avg));
            out.add(item);
        }
        return out;
    }

    private String explainTier(String name, String tier, Double avg) {
        String pct = avg != null ? Math.round(avg * 100) + "%" : "N/A";
        return switch (tier) {
            case "HIGH" -> name + " was clearly visible (" + pct + ") and suitable for confirmed measurements.";
            case "MEDIUM" -> name + " had moderate visibility (" + pct + "); interpret derived angles cautiously.";
            case "LOW" -> name + " had unreliable visibility (" + pct + ") and is excluded from confirmed results.";
            default -> name + " was unavailable or missing; never interpreted as zero.";
        };
    }

    private Double calcAngle(PoseMeasurement a, PoseMeasurement b, PoseMeasurement c) {
        if (a == null || b == null || c == null) return null;
        if (a.getXCoordinate() == null || b.getXCoordinate() == null || c.getXCoordinate() == null) return null;
        if ("LOW".equals(a.getReliabilityTier()) || "NOT_AVAILABLE".equals(a.getReliabilityTier())
                || "LOW".equals(b.getReliabilityTier()) || "NOT_AVAILABLE".equals(b.getReliabilityTier())
                || "LOW".equals(c.getReliabilityTier()) || "NOT_AVAILABLE".equals(c.getReliabilityTier())) {
            return null;
        }
        double ux = a.getXCoordinate() - b.getXCoordinate();
        double uy = a.getYCoordinate() - b.getYCoordinate();
        double vx = c.getXCoordinate() - b.getXCoordinate();
        double vy = c.getYCoordinate() - b.getYCoordinate();
        double nu = Math.hypot(ux, uy);
        double nv = Math.hypot(vx, vy);
        if (nu < 1e-6 || nv < 1e-6) return null;
        double cos = Math.max(-1.0, Math.min(1.0, (ux * vx + uy * vy) / (nu * nv)));
        return Math.round(Math.toDegrees(Math.acos(cos)) * 100.0) / 100.0;
    }
}
