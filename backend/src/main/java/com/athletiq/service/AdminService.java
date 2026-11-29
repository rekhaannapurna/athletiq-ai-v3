package com.athletiq.service;

import com.athletiq.entity.*;
import com.athletiq.exception.ApiException;
import com.athletiq.repository.*;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;

@Service
public class AdminService {

    private final UserRepository userRepository;
    private final AthleteProfileRepository athleteRepository;
    private final CoachProfileRepository coachRepository;
    private final CoachAssignmentRepository assignmentRepository;
    private final SportRepository sportRepository;
    private final ActivityRepository activityRepository;
    private final EvaluationRuleRepository ruleRepository;
    private final AnalysisRepository analysisRepository;
    private final AnalysisJobLogRepository jobLogRepository;
    private final AiEvaluationRunRepository evalRunRepository;
    private final AiClientService aiClientService;
    private final ObjectMapper objectMapper;

    public AdminService(
            UserRepository userRepository,
            AthleteProfileRepository athleteRepository,
            CoachProfileRepository coachRepository,
            CoachAssignmentRepository assignmentRepository,
            SportRepository sportRepository,
            ActivityRepository activityRepository,
            EvaluationRuleRepository ruleRepository,
            AnalysisRepository analysisRepository,
            AnalysisJobLogRepository jobLogRepository,
            AiEvaluationRunRepository evalRunRepository,
            AiClientService aiClientService,
            ObjectMapper objectMapper
    ) {
        this.userRepository = userRepository;
        this.athleteRepository = athleteRepository;
        this.coachRepository = coachRepository;
        this.assignmentRepository = assignmentRepository;
        this.sportRepository = sportRepository;
        this.activityRepository = activityRepository;
        this.ruleRepository = ruleRepository;
        this.analysisRepository = analysisRepository;
        this.jobLogRepository = jobLogRepository;
        this.evalRunRepository = evalRunRepository;
        this.aiClientService = aiClientService;
        this.objectMapper = objectMapper;
    }

    public List<Map<String, Object>> listUsers() {
        return userRepository.findAll().stream().map(u -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("userId", u.getUserId());
            m.put("fullName", u.getFullName());
            m.put("email", u.getEmail());
            m.put("role", u.getRole());
            m.put("isActive", u.getIsActive());
            m.put("createdAt", u.getCreatedAt());
            athleteRepository.findByUser_UserId(u.getUserId()).ifPresent(a -> m.put("athleteId", a.getAthleteId()));
            coachRepository.findByUser_UserId(u.getUserId()).ifPresent(c -> m.put("coachId", c.getCoachId()));
            return m;
        }).toList();
    }

    @Transactional
    public Map<String, Object> toggleUserActive(Long userId, boolean active) {
        User u = userRepository.findById(userId).orElseThrow(() -> new ApiException(404, "User not found."));
        u.setIsActive(active);
        userRepository.save(u);
        return Map.of("userId", u.getUserId(), "isActive", u.getIsActive());
    }

    @Transactional
    public Map<String, Object> assignCoach(Long coachId, Long athleteId) {
        CoachProfile coach = coachRepository.findById(coachId)
                .orElseThrow(() -> new ApiException(404, "Coach profile not found."));
        AthleteProfile athlete = athleteRepository.findById(athleteId)
                .orElseThrow(() -> new ApiException(404, "Athlete profile not found."));
        if (assignmentRepository.existsByCoach_CoachIdAndAthlete_AthleteId(coachId, athleteId)) {
            throw new ApiException(409, "Coach is already assigned to this athlete.");
        }
        CoachAssignment ca = new CoachAssignment();
        ca.setCoach(coach);
        ca.setAthlete(athlete);
        ca = assignmentRepository.save(ca);
        return Map.of(
                "assignmentId", ca.getAssignmentId(),
                "coachName", coach.getUser().getFullName(),
                "athleteName", athlete.getUser().getFullName(),
                "assignedAt", ca.getAssignedAt()
        );
    }

    public List<Map<String, Object>> listAssignments() {
        return assignmentRepository.findAll().stream().map(ca -> Map.<String, Object>of(
                "assignmentId", ca.getAssignmentId(),
                "coachId", ca.getCoach().getCoachId(),
                "coachName", ca.getCoach().getUser().getFullName(),
                "athleteId", ca.getAthlete().getAthleteId(),
                "athleteName", ca.getAthlete().getUser().getFullName(),
                "assignedAt", ca.getAssignedAt()
        )).toList();
    }

    @Transactional
    public void removeAssignment(Long assignmentId) {
        assignmentRepository.deleteById(assignmentId);
    }

    @Transactional
    public Sport createSport(String name, String description) {
        Sport s = new Sport();
        s.setSportName(name);
        s.setDescription(description);
        s.setIsActive(true);
        return sportRepository.save(s);
    }

    @Transactional
    public Activity createActivity(Long sportId, String activityName, String analysisType, boolean isImplemented) {
        Sport s = sportRepository.findById(sportId).orElseThrow(() -> new ApiException(404, "Sport not found."));
        Activity a = new Activity();
        a.setSport(s);
        a.setActivityName(activityName);
        a.setAnalysisType(analysisType != null ? analysisType : "FUTURE_MODULE");
        a.setIsImplemented(isImplemented);
        return activityRepository.save(a);
    }

    public List<EvaluationRule> listRules() {
        return ruleRepository.findAll();
    }

    @Transactional
    public EvaluationRule updateRule(Long ruleId, BigDecimal targetMin, BigDecimal targetMax, String ruleSource, Boolean isActive) {
        EvaluationRule rule = ruleRepository.findById(ruleId)
                .orElseThrow(() -> new ApiException(404, "Evaluation rule not found."));
        if (targetMin != null) rule.setTargetMin(targetMin);
        if (targetMax != null) rule.setTargetMax(targetMax);
        if (ruleSource != null && !ruleSource.isBlank()) rule.setRuleSource(ruleSource);
        if (isActive != null) rule.setIsActive(isActive);
        return ruleRepository.save(rule);
    }

    public Map<String, Object> getSystemMonitoring() {
        String aiStatus = "DOWN";
        try {
            JsonNode h = aiClientService.health();
            aiStatus = h != null ? h.path("status").asText("UP") : "UP";
        } catch (Exception ignored) {}

        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("totalUsers", userRepository.count());
        stats.put("totalAnalyses", analysisRepository.count());
        stats.put("completedAnalyses", analysisRepository.countByStatus("COMPLETED"));
        stats.put("failedAnalyses", analysisRepository.countByStatus("FAILED"));
        stats.put("queuedOrProcessing", analysisRepository.countByStatus("QUEUED") + analysisRepository.countByStatus("PROCESSING"));
        stats.put("aiServiceStatus", aiStatus);
        stats.put("recentAnalyses", analysisRepository.findTop30ByOrderByCreatedAtDesc().stream().map(a -> Map.of(
                "analysisId", a.getAnalysisId(),
                "athleteName", a.getVideo().getAthlete().getUser().getFullName(),
                "activity", a.getActivity().getActivityName(),
                "status", a.getStatus(),
                "retryCount", a.getRetryCount(),
                "processingTimeMs", Optional.ofNullable(a.getProcessingTimeMs()).orElse(0L),
                "errorMessage", Optional.ofNullable(a.getErrorMessage()).orElse(""),
                "createdAt", a.getCreatedAt()
        )).toList());
        stats.put("recentJobLogs", jobLogRepository.findTop30ByOrderByLoggedAtDesc().stream().map(l -> Map.of(
                "logId", l.getLogId(),
                "analysisId", l.getAnalysis().getAnalysisId(),
                "attemptNumber", l.getAttemptNumber(),
                "status", l.getStatus(),
                "message", l.getMessage(),
                "loggedAt", l.getLoggedAt()
        )).toList());
        stats.put("evaluationRuns", evalRunRepository.findTop20ByOrderByExecutedAtDesc());
        return stats;
    }

    @Transactional
    public AiEvaluationRun runAiEvaluationBenchmark(List<String> videoPaths) {
        JsonNode result = aiClientService.runBenchmark(videoPaths != null ? videoPaths : List.of());
        JsonNode ref = result.path("reference_geometry_evaluation");

        AiEvaluationRun run = new AiEvaluationRun();
        run.setDatasetName(ref.path("dataset_name").asText("ATHLETIQ Reference Set"));
        if (ref.hasNonNull("joint_angle_mae_deg")) {
            run.setJointAngleMaeDeg(BigDecimal.valueOf(ref.get("joint_angle_mae_deg").asDouble()));
        }
        run.setVideoSampleCount(result.path("video_sample_count").asInt(0));
        if (result.hasNonNull("processing_success_rate")) {
            run.setProcessingSuccessRate(BigDecimal.valueOf(result.get("processing_success_rate").asDouble()));
        }
        if (result.hasNonNull("failure_rate")) {
            run.setFailureRate(BigDecimal.valueOf(result.get("failure_rate").asDouble()));
        }
        try {
            run.setResultsJson(objectMapper.writeValueAsString(result));
        } catch (Exception e) {
            run.setResultsJson("{}");
        }
        return evalRunRepository.save(run);
    }
}
