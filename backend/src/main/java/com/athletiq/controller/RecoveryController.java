package com.athletiq.controller;

import com.athletiq.service.RecoveryService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.Map;

@RestController
@RequestMapping("/api/recovery")
public class RecoveryController {

    private final RecoveryService recoveryService;

    public RecoveryController(RecoveryService recoveryService) {
        this.recoveryService = recoveryService;
    }

    @GetMapping("/status")
    public ResponseEntity<Map<String, Object>> getStatus(@RequestParam(required = false) Long athleteId) {
        return ResponseEntity.ok(recoveryService.getRecoveryStatus(athleteId));
    }

    public record CheckInRequest(
            LocalDate sessionDate,
            Integer rpeScore,
            Integer durationMinutes,
            Integer sorenessLevel,
            Integer fatigueLevel,
            Double sleepHours,
            String notes
    ) {}

    @PostMapping("/check-in")
    public ResponseEntity<Map<String, Object>> checkIn(@RequestBody CheckInRequest req) {
        return ResponseEntity.status(201).body(recoveryService.logCheckIn(
                req.sessionDate(),
                req.rpeScore(),
                req.durationMinutes(),
                req.sorenessLevel(),
                req.fatigueLevel(),
                req.sleepHours(),
                req.notes()
        ));
    }
}
