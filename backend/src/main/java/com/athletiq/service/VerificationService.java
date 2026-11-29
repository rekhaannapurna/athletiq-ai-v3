package com.athletiq.service;

import com.athletiq.entity.*;
import com.athletiq.exception.ApiException;
import com.athletiq.repository.*;
import com.athletiq.security.AccessGuard;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
public class VerificationService {

    private static final Set<String> VALID_DECISIONS = Set.of(
            "CONFIRMED", "NEEDS_CORRECTION", "NOT_APPLICABLE", "ADDITIONAL_OBSERVATION"
    );

    private final CoachAssignmentRepository assignmentRepository;
    private final CoachFeedbackRepository feedbackRepository;
    private final CoachVerificationRepository verificationRepository;
    private final AnalysisRepository analysisRepository;
    private final RecommendationRepository recommendationRepository;
    private final TimelineService timelineService;
    private final NotificationService notificationService;
    private final AccessGuard accessGuard;

    public VerificationService(
            CoachAssignmentRepository assignmentRepository,
            CoachFeedbackRepository feedbackRepository,
            CoachVerificationRepository verificationRepository,
            AnalysisRepository analysisRepository,
            RecommendationRepository recommendationRepository,
            TimelineService timelineService,
            NotificationService notificationService,
            AccessGuard accessGuard
    ) {
        this.assignmentRepository = assignmentRepository;
        this.feedbackRepository = feedbackRepository;
        this.verificationRepository = verificationRepository;
        this.analysisRepository = analysisRepository;
        this.recommendationRepository = recommendationRepository;
        this.timelineService = timelineService;
        this.notificationService = notificationService;
        this.accessGuard = accessGuard;
    }

    public List<Map<String, Object>> getAssignedAthletes() {
        CoachProfile coach = accessGuard.currentCoach();
        return assignmentRepository.findByCoach_CoachId(coach.getCoachId()).stream().map(a -> {
            AthleteProfile ap = a.getAthlete();
            List<Analysis> analyses = analysisRepository.findByVideo_Athlete_AthleteIdOrderByCreatedAtDesc(ap.getAthleteId());
            long completed = analyses.stream().filter(an -> "COMPLETED".equals(an.getStatus())).count();
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("athleteId", ap.getAthleteId());
            m.put("fullName", ap.getUser().getFullName());
            m.put("email", ap.getUser().getEmail());
            m.put("preferredSport", ap.getPreferredSport());
            m.put("experienceLevel", ap.getExperienceLevel());
            m.put("dominantHand", ap.getDominantHand());
            m.put("completedAnalyses", completed);
            m.put("latestAnalysisId", analyses.isEmpty() ? null : analyses.get(0).getAnalysisId());
            m.put("assignedAt", a.getAssignedAt());
            return m;
        }).toList();
    }

    @Transactional
    public Map<String, Object> submitFeedback(Long analysisId, String feedbackText) {
        if (feedbackText == null || feedbackText.isBlank()) {
            throw new ApiException(400, "Feedback text is required.");
        }
        CoachProfile coach = accessGuard.currentCoach();
        Analysis analysis = analysisRepository.findById(analysisId)
                .orElseThrow(() -> new ApiException(404, "Analysis not found."));
        AthleteProfile athlete = analysis.getVideo().getAthlete();
        accessGuard.assertCanAccessAthlete(athlete.getAthleteId());

        CoachFeedback fb = new CoachFeedback();
        fb.setCoach(coach);
        fb.setAthlete(athlete);
        fb.setAnalysis(analysis);
        fb.setFeedbackText(feedbackText.trim());
        fb = feedbackRepository.save(fb);

        notificationService.notify(
                athlete.getUser(),
                "New Coach Feedback",
                coach.getUser().getFullName() + " reviewed Session #" + analysisId + ".",
                "COACH_FEEDBACK"
        );

        return Map.of(
                "feedbackId", fb.getFeedbackId(),
                "analysisId", analysisId,
                "coachName", coach.getUser().getFullName(),
                "feedbackText", fb.getFeedbackText(),
                "createdAt", fb.getCreatedAt()
        );
    }

    @Transactional
    public Map<String, Object> submitVerification(
            Long analysisId,
            Long recommendationId,
            String decision,
            String explanation
    ) {
        String normDecision = decision != null ? decision.trim().toUpperCase(Locale.ROOT) : "";
        if (!VALID_DECISIONS.contains(normDecision)) {
            throw new ApiException(400, "Invalid decision. Allowed: CONFIRMED, NEEDS_CORRECTION, NOT_APPLICABLE, ADDITIONAL_OBSERVATION.");
        }
        if (explanation == null || explanation.isBlank()) {
            throw new ApiException(400, "Coach explanation is required.");
        }

        CoachProfile coach = accessGuard.currentCoach();
        Analysis analysis = analysisRepository.findById(analysisId)
                .orElseThrow(() -> new ApiException(404, "Analysis not found."));
        AthleteProfile athlete = analysis.getVideo().getAthlete();
        accessGuard.assertCanAccessAthlete(athlete.getAthleteId());

        Recommendation rec = null;
        String aiSnapshot = "General session observation";
        if (recommendationId != null) {
            rec = recommendationRepository.findById(recommendationId)
                    .orElseThrow(() -> new ApiException(404, "Observation/recommendation not found."));
            if (!rec.getAnalysis().getAnalysisId().equals(analysisId)) {
                throw new ApiException(400, "Recommendation does not belong to this analysis.");
            }
            aiSnapshot = rec.getObservedResult();
        }

        CoachVerification cv = new CoachVerification();
        cv.setCoach(coach);
        cv.setAthlete(athlete);
        cv.setAnalysis(analysis);
        cv.setRecommendation(rec);
        cv.setAiObservationSnapshot(aiSnapshot);
        cv.setDecision(normDecision);
        cv.setExplanation(explanation.trim());
        cv = verificationRepository.save(cv);

        timelineService.recordMilestone(
                athlete,
                "COACH_VERIFICATION",
                "Coach Verification (" + normDecision + ")",
                coach.getUser().getFullName() + " reviewed Session #" + analysisId + ": " + explanation.trim(),
                analysisId,
                null
        );

        notificationService.notify(
                athlete.getUser(),
                "Coach Verified AI Observation",
                coach.getUser().getFullName() + " marked an observation on Session #" + analysisId + " as " + normDecision + ".",
                "COACH_VERIFICATION"
        );

        return toDto(cv);
    }

    public List<Map<String, Object>> getVerificationsForAthlete(Long requestedAthleteId) {
        AthleteProfile athlete = accessGuard.resolveAuthorizedAthlete(requestedAthleteId);
        return verificationRepository.findByAthlete_AthleteIdOrderByVerifiedAtDesc(athlete.getAthleteId())
                .stream().map(this::toDto).toList();
    }

    public List<Map<String, Object>> getCoachFeedbackHistory() {
        CoachProfile coach = accessGuard.currentCoach();
        return feedbackRepository.findByCoach_CoachIdOrderByCreatedAtDesc(coach.getCoachId())
                .stream().map(fb -> Map.<String, Object>of(
                        "feedbackId", fb.getFeedbackId(),
                        "athleteName", fb.getAthlete().getUser().getFullName(),
                        "athleteId", fb.getAthlete().getAthleteId(),
                        "analysisId", fb.getAnalysis().getAnalysisId(),
                        "feedbackText", fb.getFeedbackText(),
                        "createdAt", fb.getCreatedAt()
                )).toList();
    }

    private Map<String, Object> toDto(CoachVerification cv) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("verificationId", cv.getVerificationId());
        map.put("analysisId", cv.getAnalysis().getAnalysisId());
        map.put("athleteId", cv.getAthlete().getAthleteId());
        map.put("athleteName", cv.getAthlete().getUser().getFullName());
        map.put("coachName", cv.getCoach().getUser().getFullName());
        map.put("recommendationId", cv.getRecommendation() != null ? cv.getRecommendation().getRecommendationId() : null);
        map.put("aiObservation", cv.getAiObservationSnapshot());
        map.put("decision", cv.getDecision());
        map.put("explanation", cv.getExplanation());
        map.put("verifiedAt", cv.getVerifiedAt());
        return map;
    }
}
