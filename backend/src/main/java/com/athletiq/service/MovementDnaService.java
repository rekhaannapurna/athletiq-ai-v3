package com.athletiq.service;

import com.athletiq.entity.*;
import com.athletiq.repository.*;
import com.athletiq.security.AccessGuard;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;

@Service
public class MovementDnaService {

    private static final String DISCLAIMER =
            "ATHLETIQ Movement DNA summarizes historical video-derived pose measurements across completed sessions. " +
            "Missing data is excluded (never treated as zero). This is not biometric identification or a scientifically validated athletic identity.";

    private static final String CONSISTENCY_FORMULA =
            "CI = clamp(100 * (1 - min(CV / 100, 1)), 0, 100), where CV = (SampleSD / |Mean|) * 100";

    private static final String CONSISTENCY_DISCLAIMER =
            "Consistency measures repeatability across comparable sessions/frames (Mean, SD, Range, CV, Sample Size). " +
            "Consistency does NOT equal biomechanical correctness.";

    private final AthleteProfileRepository athleteProfileRepository;
    private final AnalysisRepository analysisRepository;
    private final PerformanceMetricRepository performanceMetricRepository;
    private final AthleteMovementProfileRepository movementProfileRepository;
    private final AccessGuard accessGuard;
    private final ObjectMapper objectMapper;

    public MovementDnaService(
            AthleteProfileRepository athleteProfileRepository,
            AnalysisRepository analysisRepository,
            PerformanceMetricRepository performanceMetricRepository,
            AthleteMovementProfileRepository movementProfileRepository,
            AccessGuard accessGuard,
            ObjectMapper objectMapper
    ) {
        this.athleteProfileRepository = athleteProfileRepository;
        this.analysisRepository = analysisRepository;
        this.performanceMetricRepository = performanceMetricRepository;
        this.movementProfileRepository = movementProfileRepository;
        this.accessGuard = accessGuard;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public Map<String, Object> refreshMovementProfile(Long athleteId) {
        AthleteProfile athlete = athleteProfileRepository.findById(athleteId).orElseThrow();
        List<Analysis> completed = analysisRepository
                .findByVideo_Athlete_AthleteIdAndStatusOrderByCreatedAtDesc(athleteId, "COMPLETED");

        // Sort oldest -> newest for trend computation
        List<Analysis> chronological = new ArrayList<>(completed);
        Collections.reverse(chronological);

        List<String> tracked = List.of(
                "front_knee_angle",
                "knee_angle_variation",
                "head_position_variation",
                "shoulder_alignment_angle",
                "hip_rotation_indicator",
                "stride_consistency",
                "body_balance_indicator"
        );

        Map<String, List<Map<String, Object>>> metricHistories = new LinkedHashMap<>();
        tracked.forEach(k -> metricHistories.put(k, new ArrayList<>()));

        for (Analysis a : chronological) {
            for (PerformanceMetric m : performanceMetricRepository.findByAnalysis_AnalysisId(a.getAnalysisId())) {
                if (metricHistories.containsKey(m.getMetricName()) && m.getMetricValue() != null) {
                    Map<String, Object> pt = new LinkedHashMap<>();
                    pt.put("analysisId", a.getAnalysisId());
                    pt.put("recordedAt", a.getCompletedAt() != null ? a.getCompletedAt().toString() : a.getCreatedAt().toString());
                    pt.put("value", m.getMetricValue().doubleValue());
                    pt.put("unit", m.getUnit());
                    pt.put("confidence", m.getConfidence() != null ? m.getConfidence().doubleValue() : null);
                    pt.put("isReliable", Boolean.TRUE.equals(m.getIsReliable()));
                    metricHistories.get(m.getMetricName()).add(pt);
                }
            }
        }

        Map<String, Object> signature = new LinkedHashMap<>();
        List<String> patterns = new ArrayList<>();
        List<Double> consistencyScores = new ArrayList<>();

        for (String key : tracked) {
            List<Map<String, Object>> history = metricHistories.get(key);
            List<Double> reliableVals = new ArrayList<>();
            List<Double> confs = new ArrayList<>();
            for (Map<String, Object> pt : history) {
                if (Boolean.TRUE.equals(pt.get("isReliable"))) {
                    reliableVals.add((Double) pt.get("value"));
                }
                if (pt.get("confidence") != null) {
                    confs.add((Double) pt.get("confidence"));
                }
            }

            Map<String, Object> consistency = computeStats(key, reliableVals);
            if (consistency.get("consistencyScore") != null) {
                consistencyScores.add((Double) consistency.get("consistencyScore"));
            }

            Double avgRel = confs.isEmpty() ? null : Math.round(confs.stream().mapToDouble(Double::doubleValue).average().orElse(0) * 1000.0) / 1000.0;
            Double latestVal = reliableVals.isEmpty() ? null : reliableVals.get(reliableVals.size() - 1);
            Double trendDelta = reliableVals.size() >= 2
                    ? Math.round((reliableVals.get(reliableVals.size() - 1) - reliableVals.get(0)) * 10000.0) / 10000.0
                    : null;

            Map<String, Object> metricSig = new LinkedHashMap<>();
            metricSig.put("sessionCountTotal", history.size());
            metricSig.put("sessionCountReliable", reliableVals.size());
            metricSig.put("latestValue", latestVal);
            metricSig.put("trendDeltaFirstToLatest", trendDelta);
            metricSig.put("avgReliability", avgRel);
            metricSig.put("consistency", consistency);
            metricSig.put("history", history);
            signature.put(key, metricSig);

            if (reliableVals.size() >= 2 && consistency.get("cvPercent") != null) {
                double cv = (Double) consistency.get("cvPercent");
                if (cv <= 15.0) {
                    patterns.add(key + ": consistent signature across " + reliableVals.size() + " reliable sessions (CV " + cv + "%).");
                } else {
                    patterns.add(key + ": noticeable variability across " + reliableVals.size() + " reliable sessions (CV " + cv + "%).");
                }
            }
        }

        Double overallCi = consistencyScores.isEmpty() ? null
                : Math.round(consistencyScores.stream().mapToDouble(Double::doubleValue).average().orElse(0) * 100.0) / 100.0;

        AthleteMovementProfile amp = movementProfileRepository.findByAthlete_AthleteId(athleteId)
                .orElseGet(() -> {
                    AthleteMovementProfile p = new AthleteMovementProfile();
                    p.setAthlete(athlete);
                    return p;
                });
        amp.setCompletedSessions(completed.size());
        amp.setOverallConsistencyScore(overallCi != null ? BigDecimal.valueOf(overallCi) : null);
        amp.setDisclaimerText(DISCLAIMER);
        try {
            amp.setSignatureJson(objectMapper.writeValueAsString(signature));
            amp.setObservedPatternsJson(objectMapper.writeValueAsString(patterns));
        } catch (Exception ignored) {}
        movementProfileRepository.save(amp);

        return buildResponse(athlete, completed.size(), overallCi, signature, patterns);
    }

    public Map<String, Object> getMovementDna(Long requestedAthleteId) {
        AthleteProfile athlete = accessGuard.resolveAuthorizedAthlete(requestedAthleteId);
        return refreshMovementProfile(athlete.getAthleteId());
    }

    private Map<String, Object> buildResponse(
            AthleteProfile athlete,
            int completedSessions,
            Double overallCi,
            Map<String, Object> signature,
            List<String> patterns
    ) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("athleteId", athlete.getAthleteId());
        out.put("athleteName", athlete.getUser().getFullName());
        out.put("dominantHand", athlete.getDominantHand());
        out.put("completedSessionCount", completedSessions);
        out.put("overallConsistencyScore", overallCi);
        out.put("consistencyFormula", CONSISTENCY_FORMULA);
        out.put("consistencyDisclaimer", CONSISTENCY_DISCLAIMER);
        out.put("signature", signature);
        out.put("observedPatterns", patterns);
        out.put("disclaimer", DISCLAIMER);
        return out;
    }

    private Map<String, Object> computeStats(String metricName, List<Double> vals) {
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("metricName", metricName);
        res.put("sampleSize", vals.size());
        res.put("formula", CONSISTENCY_FORMULA);
        res.put("disclaimer", CONSISTENCY_DISCLAIMER);
        if (vals.size() < 2) {
            res.put("mean", vals.size() == 1 ? Math.round(vals.get(0) * 10000.0) / 10000.0 : null);
            res.put("stdDev", null);
            res.put("range", null);
            res.put("cvPercent", null);
            res.put("consistencyScore", null);
            res.put("status", "INSUFFICIENT_DATA");
            return res;
        }
        double mean = vals.stream().mapToDouble(Double::doubleValue).average().orElse(0.0);
        double sq = vals.stream().mapToDouble(v -> Math.pow(v - mean, 2)).sum();
        double sd = Math.sqrt(sq / (vals.size() - 1));
        double min = vals.stream().mapToDouble(Double::doubleValue).min().orElse(0.0);
        double max = vals.stream().mapToDouble(Double::doubleValue).max().orElse(0.0);
        Double cv = Math.abs(mean) > 1e-3 ? Math.round(((sd / Math.abs(mean)) * 100.0) * 100.0) / 100.0 : null;
        Double ci = cv != null ? Math.round(Math.max(0.0, Math.min(100.0, 100.0 * (1.0 - Math.min(cv / 100.0, 1.0)))) * 100.0) / 100.0 : null;

        res.put("mean", Math.round(mean * 10000.0) / 10000.0);
        res.put("stdDev", Math.round(sd * 10000.0) / 10000.0);
        res.put("range", Math.round((max - min) * 10000.0) / 10000.0);
        res.put("cvPercent", cv);
        res.put("consistencyScore", ci);
        res.put("status", "COMPUTED");
        return res;
    }
}
