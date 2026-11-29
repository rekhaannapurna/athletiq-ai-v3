package com.athletiq.controller;

import com.athletiq.service.AnalysisService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/analysis")
public class AnalysisController {

    private final AnalysisService analysisService;

    public AnalysisController(AnalysisService analysisService) {
        this.analysisService = analysisService;
    }

    @PostMapping("/start/{videoId}")
    public ResponseEntity<Map<String, Object>> startAnalysis(
            @PathVariable Long videoId,
            @RequestParam(value = "activityId", required = false, defaultValue = "1") Long activityId
    ) {
        return ResponseEntity.accepted().body(analysisService.startAnalysis(videoId, activityId));
    }

    @GetMapping("/{analysisId}/status")
    public ResponseEntity<Map<String, Object>> getStatus(@PathVariable Long analysisId) {
        return ResponseEntity.ok(analysisService.getStatus(analysisId));
    }

    @GetMapping("/{analysisId}/results")
    public ResponseEntity<Map<String, Object>> getResults(@PathVariable Long analysisId) {
        return ResponseEntity.ok(analysisService.getFullResults(analysisId));
    }

    @GetMapping("/{analysisId}/replay")
    public ResponseEntity<Map<String, Object>> getReplay(@PathVariable Long analysisId) {
        return ResponseEntity.ok(analysisService.getReplayData(analysisId));
    }

    @GetMapping("/history")
    public ResponseEntity<List<Map<String, Object>>> getHistory(@RequestParam(required = false) Long athleteId) {
        return ResponseEntity.ok(analysisService.getHistory(athleteId));
    }
}
