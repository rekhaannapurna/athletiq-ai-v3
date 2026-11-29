package com.athletiq.service;

import com.athletiq.entity.*;
import com.athletiq.exception.ApiException;
import com.athletiq.repository.*;
import com.athletiq.security.AccessGuard;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;

@Service
public class ChangeLabService {

    private final ExperimentFocusAreaRepository focusAreaRepository;
    private final MovementBaselineRepository baselineRepository;
    private final PracticeExperimentRepository experimentRepository;
    private final PracticeDrillRepository drillRepository;
    private final AthleteDrillProgressRepository drillProgressRepository;
    private final ExperimentResultRepository resultRepository;
    private final AnalysisRepository analysisRepository;
    private final PerformanceMetricRepository metricRepository;
    private final AiClientService aiClientService;
    private final TimelineService timelineService;
    private final AccessGuard accessGuard;
    private final ObjectMapper objectMapper;

    public ChangeLabService(
            ExperimentFocusAreaRepository focusAreaRepository,
            MovementBaselineRepository baselineRepository,
            PracticeExperimentRepository experimentRepository,
            PracticeDrillRepository drillRepository,
            AthleteDrillProgressRepository drillProgressRepository,
            ExperimentResultRepository resultRepository,
            AnalysisRepository analysisRepository,
            PerformanceMetricRepository metricRepository,
            AiClientService aiClientService,
            TimelineService timelineService,
            AccessGuard accessGuard,
            ObjectMapper objectMapper
    ) {
        this.focusAreaRepository = focusAreaRepository;
        this.baselineRepository = baselineRepository;
        this.experimentRepository = experimentRepository;
        this.drillRepository = drillRepository;
        this.drillProgressRepository = drillProgressRepository;
        this.resultRepository = resultRepository;
        this.analysisRepository = analysisRepository;
        this.metricRepository = metricRepository;
        this.aiClientService = aiClientService;
        this.timelineService = timelineService;
        this.accessGuard = accessGuard;
        this.objectMapper = objectMapper;
    }

    public List<ExperimentFocusArea> listFocusAreas() {
        return focusAreaRepository.findByIsActiveTrue();
    }

    @Transactional
    public Map<String, Object> createExperiment(Long baselineAnalysisId, String focusAreaKey, String title, Integer durationDays) {
        AthleteProfile athlete = accessGuard.currentAthlete();
        Analysis baselineAnalysis = analysisRepository.findById(baselineAnalysisId)
                .orElseThrow(() -> new ApiException(404, "Baseline analysis not found."));
        if (!baselineAnalysis.getVideo().getAthlete().getAthleteId().equals(athlete.getAthleteId())) {
            throw new ApiException(403, "Forbidden: baseline analysis belongs to another athlete.");
        }
        if (!"COMPLETED".equals(baselineAnalysis.getStatus())) {
            throw new ApiException(400, "Baseline analysis must be COMPLETED before creating a practice experiment.");
        }

        ExperimentFocusArea focusArea = focusAreaRepository.findByFocusAreaKey(focusAreaKey)
                .orElseThrow(() -> new ApiException(400, "Unsupported focus area: " + focusAreaKey));

        Map<String, Object> metricMap = snapshotMetrics(baselineAnalysisId);
        Map<String, Object> videoMeta = snapshotVideoMeta(baselineAnalysis.getVideo());

        MovementBaseline baseline = new MovementBaseline();
        baseline.setAthlete(athlete);
        baseline.setAnalysis(baselineAnalysis);
        baseline.setLabel("Baseline Session #" + baselineAnalysisId + " (" + focusArea.getTitle() + ")");
        try {
            baseline.setMetricsSnapshotJson(objectMapper.writeValueAsString(metricMap));
            baseline.setVideoMetaSnapshotJson(objectMapper.writeValueAsString(videoMeta));
        } catch (Exception e) {
            throw new ApiException(500, "Failed to serialize baseline snapshot.");
        }
        baseline = baselineRepository.save(baseline);

        List<PracticeDrill> drills = drillRepository.findByFocusArea_FocusAreaIdAndIsVerifiedTrue(focusArea.getFocusAreaId());
        String combinedCriteria = drills.isEmpty()
                ? "Complete scheduled practice sessions and upload a comparable follow-up video."
                : drills.stream().map(PracticeDrill::getCompletionCriteria).reduce((a, b) -> a + " | " + b).orElse("");

        PracticeExperiment exp = new PracticeExperiment();
        exp.setAthlete(athlete);
        exp.setBaseline(baseline);
        exp.setFocusArea(focusArea);
        exp.setTitle(title != null && !title.isBlank() ? title.trim() : focusArea.getTitle() + " Experiment");
        exp.setPracticeObjective(focusArea.getPracticeObjective());
        exp.setTargetMeasurement(focusArea.getTargetMetricName());
        exp.setCompletionCriteria(combinedCriteria);
        exp.setTargetDurationDays(durationDays != null && durationDays > 0 ? durationDays : 14);
        exp.setStatus("IN_PROGRESS");
        exp = experimentRepository.save(exp);

        timelineService.recordMilestone(
                athlete,
                "EXPERIMENT_CREATED",
                "Started Change Lab Experiment: " + exp.getTitle(),
                "Baseline #" + baselineAnalysisId + " targeting " + focusArea.getTargetMetricName(),
                baselineAnalysisId,
                exp.getExperimentId()
        );

        return toExperimentDto(exp);
    }

    @Transactional
    public Map<String, Object> evaluateFollowup(Long experimentId, Long followupAnalysisId) {
        PracticeExperiment exp = experimentRepository.findById(experimentId)
                .orElseThrow(() -> new ApiException(404, "Experiment not found."));
        accessGuard.assertCanAccessAthlete(exp.getAthlete().getAthleteId());

        Analysis followup = analysisRepository.findById(followupAnalysisId)
                .orElseThrow(() -> new ApiException(404, "Follow-up analysis not found."));
        if (!followup.getVideo().getAthlete().getAthleteId().equals(exp.getAthlete().getAthleteId())) {
            throw new ApiException(403, "Follow-up video must belong to the same athlete.");
        }
        if (!"COMPLETED".equals(followup.getStatus())) {
            throw new ApiException(400, "Follow-up analysis must be COMPLETED before evaluating experiment.");
        }
        if (followup.getAnalysisId().equals(exp.getBaseline().getAnalysis().getAnalysisId())) {
            throw new ApiException(400, "Follow-up analysis must be a separate session from the baseline.");
        }

        Map<String, Object> baselineMetrics;
        Map<String, Object> baselineMeta;
        try {
            baselineMetrics = objectMapper.readValue(exp.getBaseline().getMetricsSnapshotJson(), Map.class);
            baselineMeta = objectMapper.readValue(exp.getBaseline().getVideoMetaSnapshotJson(), Map.class);
        } catch (Exception e) {
            throw new ApiException(500, "Corrupted baseline snapshot.");
        }

        Map<String, Object> followupMetrics = snapshotMetrics(followupAnalysisId);
        Map<String, Object> followupMeta = snapshotVideoMeta(followup.getVideo());

        Map<String, Object> comparison = compareWithAiOrFallback(
                baselineMeta, followupMeta, baselineMetrics, followupMetrics,
                exp.getFocusArea().getFocusAreaKey(), exp.getTargetMeasurement()
        );

        exp.setFollowupAnalysis(followup);
        exp.setStatus("EVALUATED");
        experimentRepository.save(exp);

        ExperimentResult res = resultRepository.findByExperiment_ExperimentId(experimentId)
                .orElseGet(() -> {
                    ExperimentResult er = new ExperimentResult();
                    er.setExperiment(exp);
                    return er;
                });

        res.setOutcome(String.valueOf(comparison.get("outcome")));
        res.setTargetMetricName(exp.getTargetMeasurement());
        res.setBaselineValue(toBd(comparison.get("baseline_value")));
        res.setFollowupValue(toBd(comparison.get("followup_value")));
        res.setAbsoluteDifference(toBd(comparison.get("absolute_difference")));
        res.setPercentageDifference(toBd(comparison.get("percentage_difference")));
        res.setBaselineConfidence(toBd(comparison.get("baseline_confidence")));
        res.setFollowupConfidence(toBd(comparison.get("followup_confidence")));

        @SuppressWarnings("unchecked")
        Map<String, Object> compInfo = (Map<String, Object>) comparison.get("comparability");
        boolean comparable = compInfo == null || Boolean.TRUE.equals(compInfo.get("is_comparable"));
        res.setIsComparable(comparable);
        res.setComparabilityNotes(compInfo != null ? String.valueOf(compInfo.get("comparability_issues")) : "");
        res.setQualityDifferencesText(compInfo != null ? String.valueOf(compInfo.get("recording_quality_differences")) : "");
        res.setSummary(String.valueOf(comparison.get("summary")));
        try {
            res.setComparisonSnapshotJson(objectMapper.writeValueAsString(comparison));
        } catch (Exception e) {
            res.setComparisonSnapshotJson("{}");
        }
        resultRepository.save(res);

        timelineService.recordMilestone(
                exp.getAthlete(),
                "EXPERIMENT_EVALUATED",
                "Experiment Evaluated: " + res.getOutcome(),
                res.getSummary(),
                followupAnalysisId,
                exp.getExperimentId()
        );

        return toExperimentDto(exp);
    }

    public List<Map<String, Object>> listExperiments(Long requestedAthleteId) {
        AthleteProfile athlete = accessGuard.resolveAuthorizedAthlete(requestedAthleteId);
        return experimentRepository.findByAthlete_AthleteIdOrderByCreatedAtDesc(athlete.getAthleteId())
                .stream()
                .map(this::toExperimentDto)
                .toList();
    }

    public Map<String, Object> getExperiment(Long experimentId) {
        PracticeExperiment exp = experimentRepository.findById(experimentId)
                .orElseThrow(() -> new ApiException(404, "Experiment not found."));
        accessGuard.assertCanAccessAthlete(exp.getAthlete().getAthleteId());
        return toExperimentDto(exp);
    }

    private Map<String, Object> compareWithAiOrFallback(
            Map<String, Object> baselineMeta,
            Map<String, Object> followupMeta,
            Map<String, Object> baselineMetrics,
            Map<String, Object> followupMetrics,
            String focusKey,
            String targetMetric
    ) {
        try {
            Map<String, Object> req = new LinkedHashMap<>();
            req.put("baseline_video_meta", baselineMeta);
            req.put("followup_video_meta", followupMeta);
            req.put("baseline_metrics", baselineMetrics);
            req.put("followup_metrics", followupMetrics);
            req.put("focus_area_key", focusKey);
            req.put("target_metric_name", targetMetric);
            JsonNode resp = aiClientService.compareSessions(req);
            return objectMapper.convertValue(resp, Map.class);
        } catch (Exception ex) {
            // Deterministic local comparison fallback if AI service is temporarily unreachable
            List<String> issues = new ArrayList<>();
            if (!Objects.equals(baselineMeta.get("orientation"), followupMeta.get("orientation"))) {
                issues.add("Orientation differs (" + baselineMeta.get("orientation") + " vs " + followupMeta.get("orientation") + ").");
            }
            @SuppressWarnings("unchecked")
            Map<String, Object> bT = (Map<String, Object>) baselineMetrics.getOrDefault(targetMetric, Map.of());
            @SuppressWarnings("unchecked")
            Map<String, Object> fT = (Map<String, Object>) followupMetrics.getOrDefault(targetMetric, Map.of());
            Double bVal = bT.get("metric_value") != null ? ((Number) bT.get("metric_value")).doubleValue() : null;
            Double fVal = fT.get("metric_value") != null ? ((Number) fT.get("metric_value")).doubleValue() : null;
            boolean bRel = Boolean.TRUE.equals(bT.get("is_reliable"));
            boolean fRel = Boolean.TRUE.equals(fT.get("is_reliable"));

            Double absDiff = (bVal != null && fVal != null) ? Math.round((fVal - bVal) * 10000.0) / 10000.0 : null;
            Double pctDiff = (absDiff != null && Math.abs(bVal) >= 0.05) ? Math.round((absDiff / Math.abs(bVal)) * 10000.0) / 100.0 : null;

            String outcome;
            String summary;
            if (!issues.isEmpty()) {
                outcome = "VIDEOS_NOT_COMPARABLE";
                summary = "Videos are not sufficiently comparable: " + String.join(" ", issues);
            } else if (!bRel || !fRel || bVal == null || fVal == null) {
                outcome = "INCONCLUSIVE_INSUFFICIENT_DATA";
                summary = "Inconclusive because of insufficient reliable data for " + targetMetric + ".";
            } else {
                boolean meaningful = "degrees".equals(bT.get("unit")) ? Math.abs(absDiff) >= 3.0 : Math.abs(absDiff) >= 0.03;
                outcome = meaningful ? "MEASURABLE_CHANGE_OBSERVED" : "NO_MEANINGFUL_CHANGE_DETECTED";
                summary = outcome + ": " + targetMetric + " shifted from " + bVal + " to " + fVal + " (observed difference, not causal proof).";
            }

            Map<String, Object> out = new LinkedHashMap<>();
            out.put("outcome", outcome);
            out.put("target_metric_name", targetMetric);
            out.put("baseline_value", bVal);
            out.put("followup_value", fVal);
            out.put("absolute_difference", absDiff);
            out.put("percentage_difference", pctDiff);
            out.put("baseline_confidence", bT.get("confidence"));
            out.put("followup_confidence", fT.get("confidence"));
            out.put("comparability", Map.of(
                    "is_comparable", issues.isEmpty(),
                    "comparability_issues", issues,
                    "recording_quality_differences", List.of()
            ));
            out.put("summary", summary);
            return out;
        }
    }

    private Map<String, Object> snapshotMetrics(Long analysisId) {
        Map<String, Object> map = new LinkedHashMap<>();
        for (PerformanceMetric m : metricRepository.findByAnalysis_AnalysisId(analysisId)) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("metric_value", m.getMetricValue() != null ? m.getMetricValue().doubleValue() : null);
            row.put("unit", m.getUnit());
            row.put("confidence", m.getConfidence() != null ? m.getConfidence().doubleValue() : null);
            row.put("is_reliable", Boolean.TRUE.equals(m.getIsReliable()));
            row.put("sample_size", m.getSampleSize());
            map.put(m.getMetricName(), row);
        }
        return map;
    }

    private Map<String, Object> snapshotVideoMeta(Video v) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("width", Optional.ofNullable(v.getResolutionWidth()).orElse(0));
        map.put("height", Optional.ofNullable(v.getResolutionHeight()).orElse(0));
        map.put("fps", v.getFps() != null ? v.getFps().doubleValue() : 0.0);
        map.put("orientation", Optional.ofNullable(v.getOrientation()).orElse("UNKNOWN"));
        map.put("camera_angle", Optional.ofNullable(v.getCameraAngle()).orElse("UNCERTAIN"));
        return map;
    }

    private BigDecimal toBd(Object obj) {
        if (obj instanceof Number n) return BigDecimal.valueOf(n.doubleValue());
        return null;
    }

    public Map<String, Object> toExperimentDto(PracticeExperiment exp) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("experimentId", exp.getExperimentId());
        out.put("athleteId", exp.getAthlete().getAthleteId());
        out.put("title", exp.getTitle());
        out.put("status", exp.getStatus());
        out.put("focusAreaKey", exp.getFocusArea().getFocusAreaKey());
        out.put("focusAreaTitle", exp.getFocusArea().getTitle());
        out.put("practiceObjective", exp.getPracticeObjective());
        out.put("targetMeasurement", exp.getTargetMeasurement());
        out.put("completionCriteria", exp.getCompletionCriteria());
        out.put("targetDurationDays", exp.getTargetDurationDays());
        out.put("baselineAnalysisId", exp.getBaseline().getAnalysis().getAnalysisId());
        out.put("baselineVideoId", exp.getBaseline().getAnalysis().getVideo().getVideoId());
        out.put("followupAnalysisId", exp.getFollowupAnalysis() != null ? exp.getFollowupAnalysis().getAnalysisId() : null);
        out.put("followupVideoId", exp.getFollowupAnalysis() != null ? exp.getFollowupAnalysis().getVideo().getVideoId() : null);
        out.put("drills", drillRepository.findByFocusArea_FocusAreaIdAndIsVerifiedTrue(exp.getFocusArea().getFocusAreaId()));
        out.put("drillProgress", drillProgressRepository.findByExperiment_ExperimentIdOrderByLoggedAtDesc(exp.getExperimentId())
                .stream().map(dp -> Map.of(
                        "progressId", dp.getProgressId(),
                        "drillName", dp.getDrill().getName(),
                        "practiceDate", dp.getPracticeDate(),
                        "completedSets", dp.getCompletedSets(),
                        "completedReps", dp.getCompletedReps(),
                        "durationMinutes", dp.getDurationMinutes(),
                        "notes", Optional.ofNullable(dp.getNotes()).orElse("")
                )).toList());
        resultRepository.findByExperiment_ExperimentId(exp.getExperimentId()).ifPresent(r -> {
            Map<String, Object> resMap = new LinkedHashMap<>();
            resMap.put("outcome", r.getOutcome());
            resMap.put("targetMetricName", r.getTargetMetricName());
            resMap.put("baselineValue", r.getBaselineValue());
            resMap.put("followupValue", r.getFollowupValue());
            resMap.put("absoluteDifference", r.getAbsoluteDifference());
            resMap.put("percentageDifference", r.getPercentageDifference());
            resMap.put("baselineConfidence", r.getBaselineConfidence());
            resMap.put("followupConfidence", r.getFollowupConfidence());
            resMap.put("isComparable", r.getIsComparable());
            resMap.put("comparabilityNotes", r.getComparabilityNotes());
            resMap.put("qualityDifferences", r.getQualityDifferencesText());
            resMap.put("summary", r.getSummary());
            resMap.put("evaluatedAt", r.getEvaluatedAt());
            try {
                resMap.put("comparisonSnapshot", objectMapper.readTree(r.getComparisonSnapshotJson()));
            } catch (Exception ignored) {}
            out.put("result", resMap);
        });
        out.put("createdAt", exp.getCreatedAt());
        out.put("updatedAt", exp.getUpdatedAt());
        return out;
    }
}
