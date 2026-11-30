package com.athletiq.service;

import com.athletiq.entity.*;
import com.athletiq.repository.*;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class AnalysisWorkerService {

    private static final Logger log = LoggerFactory.getLogger(AnalysisWorkerService.class);

    private final StorageService storageService;
    private final TransactionTemplate transactionTemplate;
    private final AnalysisRepository analysisRepository;
    private final VideoRepository videoRepository;
    private final PoseMeasurementRepository poseMeasurementRepository;
    private final PerformanceMetricRepository performanceMetricRepository;
    private final RecommendationRepository recommendationRepository;
    private final MovementEventRepository movementEventRepository;
    private final AnalysisJobLogRepository jobLogRepository;
    private final EvaluationRuleRepository evaluationRuleRepository;
    private final AthleteMilestoneRepository milestoneRepository;
    private final AiClientService aiClientService;
    private final MovementDnaService movementDnaService;
    private final NotificationService notificationService;
    private final ObjectMapper objectMapper;

    public AnalysisWorkerService(
            StorageService storageService,
            AnalysisRepository analysisRepository,
            VideoRepository videoRepository,
            PoseMeasurementRepository poseMeasurementRepository,
            PerformanceMetricRepository performanceMetricRepository,
            RecommendationRepository recommendationRepository,
            MovementEventRepository movementEventRepository,
            AnalysisJobLogRepository jobLogRepository,
            EvaluationRuleRepository evaluationRuleRepository,
            AthleteMilestoneRepository milestoneRepository,
            AiClientService aiClientService,
            MovementDnaService movementDnaService,
            NotificationService notificationService,
            ObjectMapper objectMapper,
            PlatformTransactionManager transactionManager
    ) {
        this.storageService = storageService;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
        this.analysisRepository = analysisRepository;
        this.videoRepository = videoRepository;
        this.poseMeasurementRepository = poseMeasurementRepository;
        this.performanceMetricRepository = performanceMetricRepository;
        this.recommendationRepository = recommendationRepository;
        this.movementEventRepository = movementEventRepository;
        this.jobLogRepository = jobLogRepository;
        this.evaluationRuleRepository = evaluationRuleRepository;
        this.milestoneRepository = milestoneRepository;
        this.aiClientService = aiClientService;
        this.movementDnaService = movementDnaService;
        this.notificationService = notificationService;
        this.objectMapper = objectMapper;
    }

    @Async("analysisExecutor")
    public void processAsync(Long analysisId) {
        int maxAttempts = 2;
        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            final int currentAttempt = attempt;
            try {
                transactionTemplate.executeWithoutResult(status -> {
                    try {
                        executeAttempt(analysisId, currentAttempt);
                    } catch (Exception e) {
                        throw new RuntimeException(e.getMessage(), e);
                    }
                });
                return;
            } catch (Exception ex) {
                String msg = ex.getCause() != null ? ex.getCause().getMessage() : ex.getMessage();
                log.warn("Analysis #{} attempt {} failed: {}", analysisId, attempt, msg, ex);
                logJob(analysisId, attempt, attempt < maxAttempts ? "RETRYING" : "FAILED", msg);
                if (attempt >= maxAttempts) {
                    markFailed(analysisId, attempt, msg);
                    return;
                }
                try {
                    Thread.sleep(800L);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    markFailed(analysisId, attempt, "Analysis thread interrupted.");
                    return;
                }
            }
        }
    }

    protected void executeAttempt(Long analysisId, int attempt) throws Exception {
        Analysis analysis = analysisRepository.findById(analysisId).orElseThrow();
        Video video = analysis.getVideo();
        Activity activity = analysis.getActivity();
        AthleteProfile athlete = video.getAthlete();

        analysis.setStatus("PROCESSING");
        analysis.setProgressPercent(15);
        analysis.setRetryCount(attempt - 1);
        analysis.setProcessingStartedAt(LocalDateTime.now());
        analysisRepository.save(analysis);
        logJob(analysisId, attempt, "PROCESSING", "Started AI pose extraction & evaluation.");

        // Build custom thresholds from DB evaluation_rules
        Map<String, Map<String, Double>> customThresholds = new LinkedHashMap<>();
        for (EvaluationRule r : evaluationRuleRepository.findByActivity_ActivityIdAndIsActiveTrue(activity.getActivityId())) {
            customThresholds.put(r.getMetricName(), Map.of(
                    "target_min", r.getTargetMin().doubleValue(),
                    "target_max", r.getTargetMax().doubleValue()
            ));
        }

        boolean useS3 = storageService.isStoredInS3(video);
        String annotatedKey = "annotated/annotated_" + analysisId + "_" + video.getVideoId() + ".mp4";
        String localAnnotatedPath = storageService.getAnnotatedDir()
                .resolve("annotated_" + analysisId + "_" + video.getVideoId() + ".mp4")
                .toString();

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("analysis_id", analysisId);
        if (useS3) {
            String sourceKey = storageService.resolveVideoKey(video);
            payload.put("video_url", storageService.presignGetUrl(sourceKey, Duration.ofMinutes(20)));
            payload.put("annotated_upload_url", storageService.presignPutUrl(annotatedKey, "video/mp4", Duration.ofMinutes(20)));
            payload.put("annotated_output_key", annotatedKey);
        } else {
            payload.put("video_path", video.getFilePath());
            payload.put("annotated_output_path", localAnnotatedPath);
        }
        payload.put("sport", activity.getSport().getSportName());
        payload.put("activity", activity.getActivityName());
        payload.put("dominant_hand", athlete.getDominantHand() != null ? athlete.getDominantHand() : "RIGHT");
        payload.put("custom_thresholds", customThresholds);
        payload.put("sample_step", 1);

        JsonNode result = aiClientService.analyzeVideo(payload);

        // Update video metadata & annotated path/object key
        JsonNode vm = result.path("video_metadata");
        if (!vm.isMissingNode()) {
            video.setResolutionWidth(vm.path("width").asInt());
            video.setResolutionHeight(vm.path("height").asInt());
            video.setFps(BigDecimal.valueOf(vm.path("fps").asDouble()));
            video.setDuration(BigDecimal.valueOf(vm.path("duration_sec").asDouble()));
            video.setOrientation(vm.path("orientation").asText());
            video.setCameraAngle(vm.path("camera_angle").asText());
        }
        if (useS3) {
            String storedAnnotatedKey = result.hasNonNull("annotated_video_path")
                    ? result.get("annotated_video_path").asText()
                    : annotatedKey;
            video.setAnnotatedObjectKey(storedAnnotatedKey);
            video.setAnnotatedFilePath(storedAnnotatedKey);
        } else if (result.hasNonNull("annotated_video_path")) {
            video.setAnnotatedFilePath(result.get("annotated_video_path").asText());
        }
        if (result.has("camera_quality")) {
            video.setCameraQualityJson(objectMapper.writeValueAsString(result.get("camera_quality")));
        }
        videoRepository.save(video);

        // Clear any prior partial outputs before saving
        poseMeasurementRepository.deleteByAnalysis_AnalysisId(analysisId);
        performanceMetricRepository.deleteByAnalysis_AnalysisId(analysisId);
        recommendationRepository.deleteByAnalysis_AnalysisId(analysisId);
        movementEventRepository.deleteByAnalysis_AnalysisId(analysisId);

        List<PoseMeasurement> poseBatch = new ArrayList<>();
        for (JsonNode frameNode : result.path("frames")) {
            int frameNum = frameNode.path("frame_number").asInt();
            BigDecimal ts = BigDecimal.valueOf(frameNode.path("timestamp_sec").asDouble());
            for (JsonNode lm : frameNode.path("landmarks")) {
                PoseMeasurement pm = new PoseMeasurement();
                pm.setAnalysis(analysis);
                pm.setFrameNumber(frameNum);
                pm.setTimestampSec(ts);
                pm.setLandmarkName(lm.path("landmark_name").asText());
                pm.setXCoordinate(lm.hasNonNull("x") ? (float) lm.get("x").asDouble() : null);
                pm.setYCoordinate(lm.hasNonNull("y") ? (float) lm.get("y").asDouble() : null);
                pm.setZCoordinate(lm.hasNonNull("z") ? (float) lm.get("z").asDouble() : null);
                pm.setVisibility(lm.hasNonNull("visibility") ? (float) lm.get("visibility").asDouble() : null);
                pm.setReliabilityTier(lm.path("reliability_tier").asText("NOT_AVAILABLE"));
                poseBatch.add(pm);
            }
        }
        poseMeasurementRepository.saveAll(poseBatch);

        List<PerformanceMetric> metricBatch = new ArrayList<>();
        for (JsonNode m : result.path("metrics")) {
            PerformanceMetric pm = new PerformanceMetric();
            pm.setAnalysis(analysis);
            pm.setMetricName(m.path("metric_name").asText());
            pm.setMetricLabel(m.path("metric_label").asText());
            pm.setMetricValue(m.hasNonNull("metric_value") ? BigDecimal.valueOf(m.get("metric_value").asDouble()) : null);
            pm.setUnit(m.path("unit").asText(""));
            pm.setConfidence(m.hasNonNull("confidence") ? BigDecimal.valueOf(m.get("confidence").asDouble()) : null);
            pm.setSampleSize(m.path("sample_size").asInt(0));
            pm.setIsReliable(m.path("is_reliable").asBoolean(false));
            pm.setFormulaRef(m.path("formula_ref").asText(null));
            metricBatch.add(pm);
        }
        performanceMetricRepository.saveAll(metricBatch);

        List<Recommendation> recBatch = new ArrayList<>();
        for (JsonNode o : result.path("observations")) {
            Recommendation rec = new Recommendation();
            rec.setAnalysis(analysis);
            rec.setObservationKey(o.path("observation_key").asText());
            rec.setMetricName(o.path("metric_name").asText(null));
            rec.setObservedResult(o.path("observed_result").asText());
            rec.setRuleReference(o.path("rule_reference").asText(null));
            rec.setRecommendationText(o.path("recommendation_text").asText());
            rec.setCategory(o.path("category").asText());
            rec.setConfidence(o.hasNonNull("confidence") ? BigDecimal.valueOf(o.get("confidence").asDouble()) : null);
            rec.setIsConfirmed(o.path("is_confirmed").asBoolean(false));
            rec.setFocusAreaKey(o.path("focus_area_key").asText(null));
            recBatch.add(rec);
        }
        recommendationRepository.saveAll(recBatch);

        List<MovementEvent> eventBatch = new ArrayList<>();
        for (JsonNode ev : result.path("movement_events")) {
            MovementEvent me = new MovementEvent();
            me.setAnalysis(analysis);
            me.setEventType(ev.path("event_type").asText());
            me.setLabel(ev.path("label").asText());
            me.setFrameNumber(ev.path("frame_number").asInt());
            me.setTimestampSec(BigDecimal.valueOf(ev.path("timestamp_sec").asDouble()));
            me.setDescription(ev.path("description").asText());
            me.setConfidence(ev.hasNonNull("confidence") ? BigDecimal.valueOf(ev.get("confidence").asDouble()) : null);
            eventBatch.add(me);
        }
        movementEventRepository.saveAll(eventBatch);

        List<String> lims = new ArrayList<>();
        result.path("limitations").forEach(n -> lims.add(n.asText()));

        analysis.setStatus("COMPLETED");
        analysis.setProgressPercent(100);
        analysis.setCompletedAt(LocalDateTime.now());
        analysis.setProcessingTimeMs(result.path("processing_time_ms").asLong(0));
        analysis.setSummary(result.path("summary").asText());
        analysis.setLimitationsText(String.join("\n", lims));
        analysis.setOverallConfidence(
                result.hasNonNull("overall_confidence") ? BigDecimal.valueOf(result.get("overall_confidence").asDouble()) : null
        );
        analysis.setConsistencyJson(objectMapper.writeValueAsString(result.path("consistency_index")));
        analysis.setRuleSnapshotJson(objectMapper.writeValueAsString(result.path("rule_snapshot")));
        analysis.setErrorMessage(null);
        analysisRepository.save(analysis);

        logJob(analysisId, attempt, "COMPLETED", "Analysis completed successfully in " + analysis.getProcessingTimeMs() + " ms.");

        // Record Milestone & Refresh Movement DNA
        long completedCount = analysisRepository
                .findByVideo_Athlete_AthleteIdAndStatusOrderByCreatedAtDesc(athlete.getAthleteId(), "COMPLETED").size();
        AthleteMilestone ms = new AthleteMilestone();
        ms.setAthlete(athlete);
        ms.setEventType(completedCount == 1 ? "FIRST_ANALYSIS" : "ANALYSIS_COMPLETED");
        ms.setTitle(completedCount == 1 ? "First Movement Analysis Completed" : "Cricket Batting Session #" + analysisId);
        ms.setDescription(analysis.getSummary());
        ms.setRelatedAnalysisId(analysisId);
        milestoneRepository.save(ms);

        movementDnaService.refreshMovementProfile(athlete.getAthleteId());

        notificationService.notify(
                athlete.getUser(),
                "Analysis Completed",
                "Your " + activity.getActivityName() + " analysis (#" + analysisId + ") is ready to review.",
                "ANALYSIS_COMPLETED"
        );
    }

    @Transactional
    protected void markFailed(Long analysisId, int attempts, String message) {
        analysisRepository.findById(analysisId).ifPresent(a -> {
            a.setStatus("FAILED");
            a.setProgressPercent(0);
            a.setRetryCount(attempts);
            a.setErrorMessage(message);
            analysisRepository.save(a);
            notificationService.notify(
                    a.getVideo().getAthlete().getUser(),
                    "Analysis Failed",
                    "Analysis #" + analysisId + " failed: " + message,
                    "ANALYSIS_FAILED"
            );
        });
    }

    private void logJob(Long analysisId, int attempt, String status, String message) {
        analysisRepository.findById(analysisId).ifPresent(a -> {
            AnalysisJobLog log = new AnalysisJobLog();
            log.setAnalysis(a);
            log.setAttemptNumber(attempt);
            log.setStatus(status);
            log.setMessage(message != null ? message : "Unknown error");
            jobLogRepository.save(log);
        });
    }
}
