package com.athletiq.service;

import com.athletiq.entity.Analysis;
import com.athletiq.entity.AthleteProfile;
import com.athletiq.entity.PerformanceMetric;
import com.athletiq.exception.ApiException;
import com.athletiq.repository.AnalysisRepository;
import com.athletiq.repository.PerformanceMetricRepository;
import com.athletiq.security.AccessGuard;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class ProgressService {

    private final AnalysisRepository analysisRepository;
    private final PerformanceMetricRepository performanceMetricRepository;
    private final AccessGuard accessGuard;

    public ProgressService(
            AnalysisRepository analysisRepository,
            PerformanceMetricRepository performanceMetricRepository,
            AccessGuard accessGuard
    ) {
        this.analysisRepository = analysisRepository;
        this.performanceMetricRepository = performanceMetricRepository;
        this.accessGuard = accessGuard;
    }

    public Map<String, Object> getSummary(Long requestedAthleteId) {
        AthleteProfile athlete = accessGuard.resolveAuthorizedAthlete(requestedAthleteId);
        List<Analysis> all = analysisRepository.findByVideo_Athlete_AthleteIdOrderByCreatedAtDesc(athlete.getAthleteId());
        List<Analysis> completed = all.stream().filter(a -> "COMPLETED".equals(a.getStatus())).toList();

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("athleteId", athlete.getAthleteId());
        out.put("totalAnalyses", all.size());
        out.put("completedAnalyses", completed.size());
        out.put("latestAnalysisId", completed.isEmpty() ? null : completed.get(0).getAnalysisId());
        out.put("latestSummary", completed.isEmpty() ? null : completed.get(0).getSummary());
        out.put("recentAnalyses", all.stream().limit(5).map(a -> Map.of(
                "analysisId", a.getAnalysisId(),
                "activity", a.getActivity().getActivityName(),
                "status", a.getStatus(),
                "overallConfidence", Optional.ofNullable(a.getOverallConfidence()).orElse(java.math.BigDecimal.ZERO),
                "createdAt", a.getCreatedAt()
        )).toList());
        return out;
    }

    public List<Map<String, Object>> getHistoryMetrics(Long requestedAthleteId) {
        AthleteProfile athlete = accessGuard.resolveAuthorizedAthlete(requestedAthleteId);
        List<Analysis> completed = analysisRepository
                .findByVideo_Athlete_AthleteIdAndStatusOrderByCreatedAtDesc(athlete.getAthleteId(), "COMPLETED");
        List<Analysis> chronological = new ArrayList<>(completed);
        Collections.reverse(chronological);

        List<Map<String, Object>> rows = new ArrayList<>();
        for (Analysis a : chronological) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("analysisId", a.getAnalysisId());
            item.put("date", a.getCompletedAt() != null ? a.getCompletedAt().toString() : a.getCreatedAt().toString());
            item.put("activity", a.getActivity().getActivityName());
            Map<String, Object> metricMap = new LinkedHashMap<>();
            for (PerformanceMetric m : performanceMetricRepository.findByAnalysis_AnalysisId(a.getAnalysisId())) {
                if (m.getMetricValue() != null && Boolean.TRUE.equals(m.getIsReliable())) {
                    metricMap.put(m.getMetricName(), m.getMetricValue().doubleValue());
                }
            }
            item.put("metrics", metricMap);
            rows.add(item);
        }
        return rows;
    }

    public Map<String, Object> compareSessions(Long baselineAnalysisId, Long currentAnalysisId) {
        Analysis prev = analysisRepository.findById(baselineAnalysisId)
                .orElseThrow(() -> new ApiException(404, "Baseline analysis not found."));
        Analysis curr = analysisRepository.findById(currentAnalysisId)
                .orElseThrow(() -> new ApiException(404, "Current analysis not found."));
        accessGuard.assertCanAccessAthlete(prev.getVideo().getAthlete().getAthleteId());
        accessGuard.assertCanAccessAthlete(curr.getVideo().getAthlete().getAthleteId());
        if (!prev.getVideo().getAthlete().getAthleteId().equals(curr.getVideo().getAthlete().getAthleteId())) {
            throw new ApiException(400, "Both sessions must belong to the same athlete.");
        }

        Map<String, PerformanceMetric> prevMap = new LinkedHashMap<>();
        performanceMetricRepository.findByAnalysis_AnalysisId(baselineAnalysisId)
                .forEach(m -> prevMap.put(m.getMetricName(), m));
        Map<String, PerformanceMetric> currMap = new LinkedHashMap<>();
        performanceMetricRepository.findByAnalysis_AnalysisId(currentAnalysisId)
                .forEach(m -> currMap.put(m.getMetricName(), m));

        List<Map<String, Object>> deltas = new ArrayList<>();
        for (String key : currMap.keySet()) {
            PerformanceMetric cm = currMap.get(key);
            PerformanceMetric pm = prevMap.get(key);
            Double pv = pm != null && pm.getMetricValue() != null ? pm.getMetricValue().doubleValue() : null;
            Double cv = cm.getMetricValue() != null ? cm.getMetricValue().doubleValue() : null;
            Double diff = (pv != null && cv != null) ? Math.round((cv - pv) * 10000.0) / 10000.0 : null;
            deltas.add(Map.of(
                    "metricName", key,
                    "metricLabel", cm.getMetricLabel(),
                    "unit", cm.getUnit(),
                    "previousValue", pv != null ? pv : "N/A",
                    "currentValue", cv != null ? cv : "N/A",
                    "difference", diff != null ? diff : "N/A",
                    "previousReliable", pm != null && Boolean.TRUE.equals(pm.getIsReliable()),
                    "currentReliable", Boolean.TRUE.equals(cm.getIsReliable())
            ));
        }

        return Map.of(
                "previousAnalysisId", baselineAnalysisId,
                "currentAnalysisId", currentAnalysisId,
                "note", "Numerical differences do not automatically represent improvement without activity-specific reference context.",
                "comparisons", deltas
        );
    }
}
