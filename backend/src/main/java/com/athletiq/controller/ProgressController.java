package com.athletiq.controller;

import com.athletiq.service.ProgressService;
import com.athletiq.service.ReportService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class ProgressController {

    private final ProgressService progressService;
    private final ReportService reportService;

    public ProgressController(ProgressService progressService, ReportService reportService) {
        this.progressService = progressService;
        this.reportService = reportService;
    }

    @GetMapping("/progress/summary")
    public ResponseEntity<Map<String, Object>> summary(@RequestParam(required = false) Long athleteId) {
        return ResponseEntity.ok(progressService.getSummary(athleteId));
    }

    @GetMapping("/progress/history")
    public ResponseEntity<List<Map<String, Object>>> history(@RequestParam(required = false) Long athleteId) {
        return ResponseEntity.ok(progressService.getHistoryMetrics(athleteId));
    }

    @GetMapping("/progress/compare")
    public ResponseEntity<Map<String, Object>> compare(
            @RequestParam Long baselineAnalysisId,
            @RequestParam Long currentAnalysisId
    ) {
        return ResponseEntity.ok(progressService.compareSessions(baselineAnalysisId, currentAnalysisId));
    }

    @GetMapping("/reports/{reportId}/download")
    public ResponseEntity<byte[]> downloadPdf(@PathVariable Long reportId) {
        byte[] pdf = reportService.generateAnalysisPdf(reportId);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=athletiq_report_" + reportId + ".pdf")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }
}
