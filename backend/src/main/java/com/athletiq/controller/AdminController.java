package com.athletiq.controller;

import com.athletiq.entity.*;
import com.athletiq.service.AdminService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    @GetMapping("/users")
    public ResponseEntity<List<Map<String, Object>>> listUsers() {
        return ResponseEntity.ok(adminService.listUsers());
    }

    public record UserStatusRequest(boolean isActive) {}

    @PatchMapping("/users/{userId}/status")
    public ResponseEntity<Map<String, Object>> setUserStatus(@PathVariable Long userId, @RequestBody UserStatusRequest req) {
        return ResponseEntity.ok(adminService.toggleUserActive(userId, req.isActive()));
    }

    @GetMapping("/assignments")
    public ResponseEntity<List<Map<String, Object>>> listAssignments() {
        return ResponseEntity.ok(adminService.listAssignments());
    }

    public record AssignCoachRequest(Long coachId, Long athleteId) {}

    @PostMapping("/assignments")
    public ResponseEntity<Map<String, Object>> assignCoach(@RequestBody AssignCoachRequest req) {
        return ResponseEntity.status(201).body(adminService.assignCoach(req.coachId(), req.athleteId()));
    }

    @DeleteMapping("/assignments/{id}")
    public ResponseEntity<Void> removeAssignment(@PathVariable Long id) {
        adminService.removeAssignment(id);
        return ResponseEntity.noContent().build();
    }

    public record CreateSportRequest(String sportName, String description) {}

    @PostMapping("/sports")
    public ResponseEntity<Sport> createSport(@RequestBody CreateSportRequest req) {
        return ResponseEntity.status(201).body(adminService.createSport(req.sportName(), req.description()));
    }

    public record CreateActivityRequest(Long sportId, String activityName, String analysisType, boolean isImplemented) {}

    @PostMapping("/activities")
    public ResponseEntity<Activity> createActivity(@RequestBody CreateActivityRequest req) {
        return ResponseEntity.status(201).body(adminService.createActivity(
                req.sportId(), req.activityName(), req.analysisType(), req.isImplemented()
        ));
    }

    @GetMapping("/rules")
    public ResponseEntity<List<EvaluationRule>> listRules() {
        return ResponseEntity.ok(adminService.listRules());
    }

    public record UpdateRuleRequest(BigDecimal targetMin, BigDecimal targetMax, String ruleSource, Boolean isActive) {}

    @PutMapping("/rules/{ruleId}")
    public ResponseEntity<EvaluationRule> updateRule(@PathVariable Long ruleId, @RequestBody UpdateRuleRequest req) {
        return ResponseEntity.ok(adminService.updateRule(ruleId, req.targetMin(), req.targetMax(), req.ruleSource(), req.isActive()));
    }

    @GetMapping("/monitoring")
    public ResponseEntity<Map<String, Object>> monitoring() {
        return ResponseEntity.ok(adminService.getSystemMonitoring());
    }

    public record EvalBenchmarkRequest(List<String> videoPaths) {}

    @PostMapping("/evaluation/run")
    public ResponseEntity<AiEvaluationRun> runEvaluation(@RequestBody(required = false) EvalBenchmarkRequest req) {
        return ResponseEntity.ok(adminService.runAiEvaluationBenchmark(req != null ? req.videoPaths() : List.of()));
    }
}
