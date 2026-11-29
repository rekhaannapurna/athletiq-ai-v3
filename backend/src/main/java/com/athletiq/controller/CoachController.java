package com.athletiq.controller;

import com.athletiq.service.VerificationService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/coach")
public class CoachController {

    private final VerificationService verificationService;

    public CoachController(VerificationService verificationService) {
        this.verificationService = verificationService;
    }

    @GetMapping("/athletes")
    public ResponseEntity<List<Map<String, Object>>> getAssignedAthletes() {
        return ResponseEntity.ok(verificationService.getAssignedAthletes());
    }

    public record FeedbackRequest(Long analysisId, String feedbackText) {}

    @PostMapping("/feedback")
    public ResponseEntity<Map<String, Object>> postFeedback(@RequestBody FeedbackRequest req) {
        return ResponseEntity.status(201).body(verificationService.submitFeedback(req.analysisId(), req.feedbackText()));
    }

    @GetMapping("/feedback")
    public ResponseEntity<List<Map<String, Object>>> listCoachFeedback() {
        return ResponseEntity.ok(verificationService.getCoachFeedbackHistory());
    }

    public record VerificationRequest(Long analysisId, Long recommendationId, String decision, String explanation) {}

    @PostMapping("/verifications")
    public ResponseEntity<Map<String, Object>> postVerification(@RequestBody VerificationRequest req) {
        return ResponseEntity.status(201).body(verificationService.submitVerification(
                req.analysisId(), req.recommendationId(), req.decision(), req.explanation()
        ));
    }

    @GetMapping("/verifications")
    public ResponseEntity<List<Map<String, Object>>> listVerifications(@RequestParam Long athleteId) {
        return ResponseEntity.ok(verificationService.getVerificationsForAthlete(athleteId));
    }
}
