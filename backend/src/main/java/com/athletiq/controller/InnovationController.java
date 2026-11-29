package com.athletiq.controller;

import com.athletiq.entity.ExperimentFocusArea;
import com.athletiq.entity.PracticeDrill;
import com.athletiq.service.*;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class InnovationController {

    private final MovementDnaService movementDnaService;
    private final TimelineService timelineService;
    private final ChangeLabService changeLabService;
    private final PracticeService practiceService;
    private final CompanionService companionService;

    public InnovationController(
            MovementDnaService movementDnaService,
            TimelineService timelineService,
            ChangeLabService changeLabService,
            PracticeService practiceService,
            CompanionService companionService
    ) {
        this.movementDnaService = movementDnaService;
        this.timelineService = timelineService;
        this.changeLabService = changeLabService;
        this.practiceService = practiceService;
        this.companionService = companionService;
    }

    @GetMapping("/movement-dna")
    public ResponseEntity<Map<String, Object>> getMovementDna(@RequestParam(required = false) Long athleteId) {
        return ResponseEntity.ok(movementDnaService.getMovementDna(athleteId));
    }

    @GetMapping("/timeline")
    public ResponseEntity<List<Map<String, Object>>> getTimeline(@RequestParam(required = false) Long athleteId) {
        return ResponseEntity.ok(timelineService.getTimeline(athleteId));
    }

    @GetMapping("/change-lab/focus-areas")
    public ResponseEntity<List<ExperimentFocusArea>> getFocusAreas() {
        return ResponseEntity.ok(changeLabService.listFocusAreas());
    }

    public record CreateExperimentRequest(Long baselineAnalysisId, String focusAreaKey, String title, Integer targetDurationDays) {}

    @PostMapping("/change-lab/experiments")
    public ResponseEntity<Map<String, Object>> createExperiment(@RequestBody CreateExperimentRequest req) {
        return ResponseEntity.status(201).body(changeLabService.createExperiment(
                req.baselineAnalysisId(), req.focusAreaKey(), req.title(), req.targetDurationDays()
        ));
    }

    @GetMapping("/change-lab/experiments")
    public ResponseEntity<List<Map<String, Object>>> listExperiments(@RequestParam(required = false) Long athleteId) {
        return ResponseEntity.ok(changeLabService.listExperiments(athleteId));
    }

    @GetMapping("/change-lab/experiments/{id}")
    public ResponseEntity<Map<String, Object>> getExperiment(@PathVariable Long id) {
        return ResponseEntity.ok(changeLabService.getExperiment(id));
    }

    public record EvaluateExperimentRequest(Long followupAnalysisId) {}

    @PostMapping("/change-lab/experiments/{id}/evaluate")
    public ResponseEntity<Map<String, Object>> evaluateExperiment(
            @PathVariable Long id,
            @RequestBody EvaluateExperimentRequest req
    ) {
        return ResponseEntity.ok(changeLabService.evaluateFollowup(id, req.followupAnalysisId()));
    }

    @GetMapping("/practice/drills")
    public ResponseEntity<List<PracticeDrill>> listDrills(@RequestParam(required = false) Long focusAreaId) {
        return ResponseEntity.ok(practiceService.listVerifiedDrills(focusAreaId));
    }

    @GetMapping("/practice/planner")
    public ResponseEntity<Map<String, Object>> getPlanner(@RequestParam(required = false) Long athleteId) {
        return ResponseEntity.ok(practiceService.getPlannerSummary(athleteId));
    }

    public record LogDrillRequest(
            Long drillId,
            Long experimentId,
            LocalDate practiceDate,
            Integer completedSets,
            Integer completedReps,
            Integer durationMinutes,
            String notes
    ) {}

    @PostMapping("/practice/log")
    public ResponseEntity<Map<String, Object>> logDrill(@RequestBody LogDrillRequest req) {
        return ResponseEntity.status(201).body(practiceService.logDrillCompletion(
                req.drillId(), req.experimentId(), req.practiceDate(),
                req.completedSets(), req.completedReps(), req.durationMinutes(), req.notes()
        ));
    }

    public record AskCompanionRequest(String question) {}

    @PostMapping("/companion/ask")
    public ResponseEntity<Map<String, Object>> askCompanion(@RequestBody AskCompanionRequest req) {
        return ResponseEntity.ok(companionService.ask(req.question()));
    }

    @GetMapping("/companion/history")
    public ResponseEntity<List<Map<String, Object>>> getCompanionHistory() {
        return ResponseEntity.ok(companionService.getHistory());
    }
}
