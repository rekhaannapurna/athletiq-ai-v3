package com.athletiq.service;

import com.athletiq.entity.*;
import com.athletiq.repository.*;
import com.athletiq.security.AccessGuard;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
public class CompanionService {

    private final AnalysisRepository analysisRepository;
    private final PerformanceMetricRepository metricRepository;
    private final RecommendationRepository recommendationRepository;
    private final EvaluationRuleRepository ruleRepository;
    private final PracticeDrillRepository drillRepository;
    private final AiAssistantConversationRepository conversationRepository;
    private final ChangeLabService changeLabService;
    private final MovementDnaService movementDnaService;
    private final AiClientService aiClientService;
    private final AccessGuard accessGuard;
    private final ObjectMapper objectMapper;

    public CompanionService(
            AnalysisRepository analysisRepository,
            PerformanceMetricRepository metricRepository,
            RecommendationRepository recommendationRepository,
            EvaluationRuleRepository ruleRepository,
            PracticeDrillRepository drillRepository,
            AiAssistantConversationRepository conversationRepository,
            ChangeLabService changeLabService,
            MovementDnaService movementDnaService,
            AiClientService aiClientService,
            AccessGuard accessGuard,
            ObjectMapper objectMapper
    ) {
        this.analysisRepository = analysisRepository;
        this.metricRepository = metricRepository;
        this.recommendationRepository = recommendationRepository;
        this.ruleRepository = ruleRepository;
        this.drillRepository = drillRepository;
        this.conversationRepository = conversationRepository;
        this.changeLabService = changeLabService;
        this.movementDnaService = movementDnaService;
        this.aiClientService = aiClientService;
        this.accessGuard = accessGuard;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public Map<String, Object> ask(String question) {
        AthleteProfile athlete = accessGuard.currentAthlete();
        Long athleteId = athlete.getAthleteId();

        List<Analysis> analyses = analysisRepository.findByVideo_Athlete_AthleteIdOrderByCreatedAtDesc(athleteId);
        List<Map<String, Object>> analysisPayloads = new ArrayList<>();
        for (Analysis a : analyses) {
            Map<String, Object> am = new LinkedHashMap<>();
            am.put("analysis_id", a.getAnalysisId());
            am.put("status", a.getStatus());
            am.put("summary", a.getSummary());
            am.put("metrics", metricRepository.findByAnalysis_AnalysisId(a.getAnalysisId()).stream().map(m -> {
                Map<String, Object> mm = new LinkedHashMap<>();
                mm.put("metric_name", m.getMetricName());
                mm.put("metric_label", m.getMetricLabel());
                mm.put("metric_value", m.getMetricValue() != null ? m.getMetricValue().doubleValue() : null);
                mm.put("unit", m.getUnit());
                mm.put("confidence", m.getConfidence() != null ? m.getConfidence().doubleValue() : null);
                mm.put("sample_size", m.getSampleSize());
                mm.put("is_reliable", Boolean.TRUE.equals(m.getIsReliable()));
                return mm;
            }).toList());
            am.put("observations", recommendationRepository.findByAnalysis_AnalysisId(a.getAnalysisId()).stream().map(r -> {
                Map<String, Object> rm = new LinkedHashMap<>();
                rm.put("metric_name", r.getMetricName());
                rm.put("observed_result", r.getObservedResult());
                rm.put("recommendation_text", r.getRecommendationText());
                rm.put("category", r.getCategory());
                rm.put("focus_area_key", r.getFocusAreaKey());
                return rm;
            }).toList());
            analysisPayloads.add(am);
        }

        Map<String, Object> dna = movementDnaService.getMovementDna(athleteId);
        List<Map<String, Object>> experiments = changeLabService.listExperiments(athleteId);
        Map<String, Object> rulesMap = new LinkedHashMap<>();
        ruleRepository.findByActivity_ActivityIdAndIsActiveTrue(1L).forEach(r -> rulesMap.put(r.getMetricName(), Map.of(
                "target_min", r.getTargetMin().doubleValue(),
                "target_max", r.getTargetMax().doubleValue(),
                "rule_source", r.getRuleSource()
        )));

        List<Map<String, Object>> drills = drillRepository.findByIsVerifiedTrue().stream().map(d -> Map.<String, Object>of(
                "focus_area_key", d.getFocusArea().getFocusAreaKey(),
                "name", d.getName(),
                "sets", d.getSets(),
                "repetitions", d.getRepetitions(),
                "duration_minutes", d.getDurationMinutes(),
                "completion_criteria", d.getCompletionCriteria()
        )).toList();

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("athlete_name", athlete.getUser().getFullName());
        payload.put("question", question);
        payload.put("analyses", analysisPayloads);
        payload.put("movement_dna", dna);
        payload.put("active_experiments", experiments);
        payload.put("verified_rules", rulesMap);
        payload.put("drill_library", drills);

        Map<String, Object> response;
        try {
            JsonNode node = aiClientService.queryCompanion(payload);
            response = objectMapper.convertValue(node, Map.class);
        } catch (Exception ex) {
            response = localRuleFallback(athlete.getUser().getFullName(), question, analysisPayloads, experiments);
        }

        AiAssistantConversation saved = new AiAssistantConversation();
        saved.setAthlete(athlete);
        saved.setQuestion(question);
        saved.setAnswer(String.valueOf(response.get("answer")));
        saved.setResponseMode(String.valueOf(response.getOrDefault("mode", "RULE_BASED_GROUNDED")));
        try {
            saved.setCitationsJson(objectMapper.writeValueAsString(response.getOrDefault("citations", List.of())));
            saved.setUncertaintiesJson(objectMapper.writeValueAsString(response.getOrDefault("uncertainties", List.of())));
        } catch (Exception ignored) {}
        conversationRepository.save(saved);

        return response;
    }

    public List<Map<String, Object>> getHistory() {
        AthleteProfile athlete = accessGuard.currentAthlete();
        return conversationRepository.findByAthlete_AthleteIdOrderByCreatedAtDesc(athlete.getAthleteId())
                .stream().map(c -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("conversationId", c.getConversationId());
                    m.put("question", c.getQuestion());
                    m.put("answer", c.getAnswer());
                    m.put("responseMode", c.getResponseMode());
                    m.put("createdAt", c.getCreatedAt());
                    try {
                        if (c.getCitationsJson() != null) m.put("citations", objectMapper.readTree(c.getCitationsJson()));
                        if (c.getUncertaintiesJson() != null) m.put("uncertainties", objectMapper.readTree(c.getUncertaintiesJson()));
                    } catch (Exception ignored) {}
                    return m;
                }).toList();
    }

    private Map<String, Object> localRuleFallback(
            String athleteName,
            String question,
            List<Map<String, Object>> analyses,
            List<Map<String, Object>> experiments
    ) {
        String q = question.toLowerCase(Locale.ROOT);
        if (q.contains("injury") || q.contains("pain") || q.contains("doctor")) {
            return Map.of(
                    "answer", "I cannot provide medical advice or injury predictions. Please consult a qualified clinician.",
                    "citations", List.of(),
                    "uncertainties", List.of("Medical guidance is outside system scope."),
                    "mode", "BACKEND_RULE_GUARDRAIL"
            );
        }
        List<Map<String, Object>> completed = analyses.stream().filter(a -> "COMPLETED".equals(a.get("status"))).toList();
        if (completed.isEmpty()) {
            return Map.of(
                    "answer", "Hi " + athleteName + ", no completed analysis sessions exist yet. Upload a video to start.",
                    "citations", List.of(),
                    "uncertainties", List.of("No completed sessions stored."),
                    "mode", "BACKEND_RULE_FALLBACK"
            );
        }
        Map<String, Object> latest = completed.get(0);
        return Map.of(
                "answer", "Grounded in Session #" + latest.get("analysis_id") + ": " + latest.get("summary"),
                "citations", List.of(Map.of("type", "analysis", "analysis_id", latest.get("analysis_id"))),
                "uncertainties", List.of("Python AI assistant service was offline; summarized directly from stored SQL session records."),
                "mode", "BACKEND_RULE_FALLBACK"
        );
    }
}
