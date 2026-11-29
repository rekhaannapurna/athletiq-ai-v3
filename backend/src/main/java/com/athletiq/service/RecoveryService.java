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
import java.time.LocalDate;
import java.util.*;

@Service
public class RecoveryService {

    private static final String DISCLAIMER =
            "Strain indicators and recovery suggestions are informational training-load and 2D movement proxies only. " +
            "They are NOT a medical diagnosis, clinical assessment, or injury prediction. Consult a qualified sports physician " +
            "or physiotherapist for pain, swelling, or suspected injury.";

    private final TrainingLoadLogRepository loadLogRepository;
    private final RecoveryAssessmentRepository assessmentRepository;
    private final AnalysisRepository analysisRepository;
    private final PerformanceMetricRepository metricRepository;
    private final AthleteDrillProgressRepository drillProgressRepository;
    private final AiClientService aiClientService;
    private final TimelineService timelineService;
    private final AccessGuard accessGuard;
    private final ObjectMapper objectMapper;

    public RecoveryService(
            TrainingLoadLogRepository loadLogRepository,
            RecoveryAssessmentRepository assessmentRepository,
            AnalysisRepository analysisRepository,
            PerformanceMetricRepository metricRepository,
            AthleteDrillProgressRepository drillProgressRepository,
            AiClientService aiClientService,
            TimelineService timelineService,
            AccessGuard accessGuard,
            ObjectMapper objectMapper
    ) {
        this.loadLogRepository = loadLogRepository;
        this.assessmentRepository = assessmentRepository;
        this.analysisRepository = analysisRepository;
        this.metricRepository = metricRepository;
        this.drillProgressRepository = drillProgressRepository;
        this.aiClientService = aiClientService;
        this.timelineService = timelineService;
        this.accessGuard = accessGuard;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public Map<String, Object> logCheckIn(
            LocalDate sessionDate,
            Integer rpeScore,
            Integer durationMinutes,
            Integer sorenessLevel,
            Integer fatigueLevel,
            Double sleepHours,
            String notes
    ) {
        if (rpeScore == null || rpeScore < 1 || rpeScore > 10) {
            throw new ApiException(400, "RPE score must be between 1 and 10.");
        }
        if (durationMinutes == null || durationMinutes < 1 || durationMinutes > 600) {
            throw new ApiException(400, "Duration minutes must be between 1 and 600.");
        }
        if (sorenessLevel == null || sorenessLevel < 1 || sorenessLevel > 5) {
            throw new ApiException(400, "Soreness level must be between 1 and 5.");
        }
        if (fatigueLevel == null || fatigueLevel < 1 || fatigueLevel > 5) {
            throw new ApiException(400, "Fatigue level must be between 1 and 5.");
        }

        AthleteProfile athlete = accessGuard.currentAthlete();
        TrainingLoadLog log = new TrainingLoadLog();
        log.setAthlete(athlete);
        log.setSessionDate(sessionDate != null ? sessionDate : LocalDate.now());
        log.setRpeScore(rpeScore);
        log.setDurationMinutes(durationMinutes);
        log.setSorenessLevel(sorenessLevel);
        log.setFatigueLevel(fatigueLevel);
        log.setSleepHours(sleepHours != null ? BigDecimal.valueOf(sleepHours) : null);
        log.setNotes(notes);
        log = loadLogRepository.save(log);

        timelineService.recordMilestone(
                athlete,
                "RECOVERY_CHECKIN",
                "Logged Training Load & Recovery Check-In",
                durationMinutes + " min (RPE " + rpeScore + "/10, Soreness " + sorenessLevel + "/5"
                        + (sleepHours != null ? ", Sleep " + sleepHours + "h" : "") + ")",
                null,
                null
        );

        return getRecoveryStatus(athlete.getAthleteId());
    }

    @Transactional
    public Map<String, Object> getRecoveryStatus(Long requestedAthleteId) {
        AthleteProfile athlete = accessGuard.resolveAuthorizedAthlete(requestedAthleteId);
        Long athleteId = athlete.getAthleteId();

        List<Analysis> completed = analysisRepository
                .findByVideo_Athlete_AthleteIdAndStatusOrderByCreatedAtDesc(athleteId, "COMPLETED");
        Long latestAnalysisId = completed.isEmpty() ? null : completed.get(0).getAnalysisId();

        List<Map<String, Object>> latestMetrics = new ArrayList<>();
        if (latestAnalysisId != null) {
            for (PerformanceMetric m : metricRepository.findByAnalysis_AnalysisId(latestAnalysisId)) {
                Map<String, Object> mm = new LinkedHashMap<>();
                mm.put("metric_name", m.getMetricName());
                mm.put("metric_value", m.getMetricValue() != null ? m.getMetricValue().doubleValue() : null);
                mm.put("unit", m.getUnit());
                mm.put("is_reliable", Boolean.TRUE.equals(m.getIsReliable()));
                latestMetrics.add(mm);
            }
        }

        LocalDate sevenDaysAgo = LocalDate.now().minusDays(6);
        List<TrainingLoadLog> recentLogs = loadLogRepository
                .findByAthlete_AthleteIdAndSessionDateGreaterThanEqualOrderBySessionDateDescLoggedAtDesc(athleteId, sevenDaysAgo);

        List<Map<String, Object>> logPayloads = new ArrayList<>();
        for (TrainingLoadLog l : recentLogs) {
            Map<String, Object> lm = new LinkedHashMap<>();
            lm.put("session_date", l.getSessionDate().toString());
            lm.put("rpe_score", l.getRpeScore());
            lm.put("duration_minutes", l.getDurationMinutes());
            lm.put("soreness_level", l.getSorenessLevel());
            lm.put("fatigue_level", l.getFatigueLevel());
            lm.put("sleep_hours", l.getSleepHours() != null ? l.getSleepHours().doubleValue() : null);
            logPayloads.add(lm);
        }

        // Also include drill minutes from last 7 days if no manual load logs cover them
        int drillMinutes7d = drillProgressRepository
                .findByAthlete_AthleteIdOrderByPracticeDateDescLoggedAtDesc(athleteId)
                .stream()
                .filter(d -> !d.getPracticeDate().isBefore(sevenDaysAgo))
                .mapToInt(AthleteDrillProgress::getDurationMinutes)
                .sum();

        Map<String, Object> assessed = assessWithAiOrFallback(latestMetrics, logPayloads);

        RecoveryAssessment saved = new RecoveryAssessment();
        saved.setAthlete(athlete);
        saved.setLatestAnalysisId(latestAnalysisId);
        saved.setStrainLevel(String.valueOf(assessed.get("overall_strain_level")));
        saved.setAcuteLoadMinutes(((Number) assessed.getOrDefault("acute_load_minutes_7d", 0)).intValue());
        if (assessed.get("avg_soreness") instanceof Number n) saved.setAvgSoreness(BigDecimal.valueOf(n.doubleValue()));
        if (assessed.get("avg_sleep_hours") instanceof Number n) saved.setAvgSleepHours(BigDecimal.valueOf(n.doubleValue()));
        saved.setDisclaimerText(DISCLAIMER);
        try {
            saved.setIndicatorsJson(objectMapper.writeValueAsString(assessed.get("indicators")));
            saved.setGuidanceJson(objectMapper.writeValueAsString(assessed.get("recovery_guidance")));
        } catch (Exception e) {
            saved.setIndicatorsJson("[]");
            saved.setGuidanceJson("[]");
        }
        assessmentRepository.save(saved);

        List<Map<String, Object>> allHistory = loadLogRepository
                .findByAthlete_AthleteIdOrderBySessionDateDescLoggedAtDesc(athleteId)
                .stream()
                .map(l -> {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("loadId", l.getLoadId());
                    item.put("sessionDate", l.getSessionDate());
                    item.put("rpeScore", l.getRpeScore());
                    item.put("durationMinutes", l.getDurationMinutes());
                    item.put("sorenessLevel", l.getSorenessLevel());
                    item.put("fatigueLevel", l.getFatigueLevel());
                    item.put("sleepHours", l.getSleepHours());
                    item.put("notes", l.getNotes());
                    return item;
                }).toList();

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("athleteId", athleteId);
        response.put("athleteName", athlete.getUser().getFullName());
        response.put("latestAnalysisId", latestAnalysisId);
        response.put("overallStrainLevel", assessed.get("overall_strain_level"));
        response.put("acuteLoadMinutes7d", assessed.get("acute_load_minutes_7d"));
        response.put("loggedDrillMinutes7d", drillMinutes7d);
        response.put("avgRpe", assessed.get("avg_rpe"));
        response.put("avgSoreness", assessed.get("avg_soreness"));
        response.put("avgSleepHours", assessed.get("avg_sleep_hours"));
        response.put("indicators", assessed.get("indicators"));
        response.put("recoveryGuidance", assessed.get("recovery_guidance"));
        response.put("checkInHistory", allHistory);
        response.put("disclaimer", DISCLAIMER);
        return response;
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> assessWithAiOrFallback(
            List<Map<String, Object>> latestMetrics,
            List<Map<String, Object>> loadLogs
    ) {
        try {
            JsonNode node = aiClientService.assessRecovery(latestMetrics, loadLogs);
            return objectMapper.convertValue(node, Map.class);
        } catch (Exception ex) {
            // Deterministic fallback if AI service is temporarily unreachable
            List<Map<String, Object>> indicators = new ArrayList<>();
            List<Map<String, Object>> guidance = new ArrayList<>();
            int elevated = 0;
            int moderate = 0;

            Map<String, Map<String, Object>> mMap = new LinkedHashMap<>();
            for (Map<String, Object> m : latestMetrics) {
                if (Boolean.TRUE.equals(m.get("is_reliable")) && m.get("metric_value") != null) {
                    mMap.put(String.valueOf(m.get("metric_name")), m);
                }
            }

            if (mMap.containsKey("knee_angle_variation")) {
                double val = ((Number) mMap.get("knee_angle_variation").get("metric_value")).doubleValue();
                String lvl = val > 20.0 ? "ELEVATED" : val > 14.0 ? "MODERATE" : "LOW";
                if ("ELEVATED".equals(lvl)) {
                    elevated++;
                    guidance.add(Map.of("category", "MOBILITY_AND_CONTROL", "title", "Lower-Body Stability & Eccentric Warm-Up",
                            "action", "Prioritize 10 min of hip-hinge, ankle mobility, and slow-tempo lunge holds before batting."));
                } else if ("MODERATE".equals(lvl)) {
                    moderate++;
                }
                indicators.add(Map.of("key", "knee_oscillation_strain", "label", "Lower-Limb Knee Stability Demand",
                        "level", lvl, "measured_value", val + " degrees SD",
                        "detail", "Derived from latest reliable knee_angle_variation."));
            } else {
                indicators.add(Map.of("key", "knee_oscillation_strain", "label", "Lower-Limb Knee Stability Demand",
                        "level", "INSUFFICIENT_DATA", "measured_value", "Unavailable",
                        "detail", "Complete a reliable batting analysis to evaluate knee stability demand."));
            }

            int totalMin = loadLogs.stream().mapToInt(l -> ((Number) l.get("duration_minutes")).intValue()).sum();
            Double avgSoreness = loadLogs.isEmpty() ? null : Math.round(loadLogs.stream().mapToInt(l -> ((Number) l.get("soreness_level")).intValue()).average().orElse(0) * 100.0) / 100.0;
            List<Double> sleepVals = loadLogs.stream().map(l -> l.get("sleep_hours")).filter(Objects::nonNull).map(o -> ((Number) o).doubleValue()).toList();
            Double avgSleep = sleepVals.isEmpty() ? null : Math.round(sleepVals.stream().mapToDouble(Double::doubleValue).average().orElse(0) * 100.0) / 100.0;
            Double avgRpe = loadLogs.isEmpty() ? null : Math.round(loadLogs.stream().mapToInt(l -> ((Number) l.get("rpe_score")).intValue()).average().orElse(0) * 100.0) / 100.0;

            String wLvl = loadLogs.isEmpty() ? "INSUFFICIENT_DATA" : (totalMin > 360 || (avgSoreness != null && avgSoreness >= 4.0)) ? "ELEVATED" : (totalMin > 200 || (avgSoreness != null && avgSoreness >= 3.0)) ? "MODERATE" : "LOW";
            if ("ELEVATED".equals(wLvl)) {
                elevated++;
                guidance.add(Map.of("category", "WORKLOAD_PACING", "title", "Schedule an Active Recovery / Low-Impact Session",
                        "action", "Reduce high-intensity volume by 30–40% for 24–48 hours; prioritize hydration and mobility."));
            } else if ("MODERATE".equals(wLvl)) {
                moderate++;
            }
            indicators.add(Map.of("key", "acute_workload_strain", "label", "7-Day Training Load & Soreness",
                    "level", wLvl, "measured_value", loadLogs.isEmpty() ? "No logs" : totalMin + " min",
                    "detail", loadLogs.isEmpty() ? "No recent check-ins logged." : "7-day workload " + totalMin + " min, avg soreness " + avgSoreness + "/5."));

            if (guidance.isEmpty()) {
                guidance.add(Map.of("category", "BASELINE_RECOVERY", "title", "Standard Post-Session Cool-Down",
                        "action", "Maintain 8–10 minutes of lower-body and forearm stretching plus hydration after nets."));
            }

            String overall = (mMap.isEmpty() && loadLogs.isEmpty()) ? "INSUFFICIENT_DATA" : elevated > 0 ? "ELEVATED" : moderate > 0 ? "MODERATE" : "LOW";
            Map<String, Object> out = new LinkedHashMap<>();
            out.put("overall_strain_level", overall);
            out.put("acute_load_minutes_7d", totalMin);
            out.put("avg_rpe", avgRpe);
            out.put("avg_soreness", avgSoreness);
            out.put("avg_sleep_hours", avgSleep);
            out.put("indicators", indicators);
            out.put("recovery_guidance", guidance);
            return out;
        }
    }
}
