package com.athletiq.controller;

import com.athletiq.entity.Activity;
import com.athletiq.entity.Sport;
import com.athletiq.repository.ActivityRepository;
import com.athletiq.repository.SportRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class SportController {

    private final SportRepository sportRepository;
    private final ActivityRepository activityRepository;

    public SportController(SportRepository sportRepository, ActivityRepository activityRepository) {
        this.sportRepository = sportRepository;
        this.activityRepository = activityRepository;
    }

    @GetMapping("/health")
    public ResponseEntity<Map<String, String>> health() {
        return ResponseEntity.ok(Map.of("status", "UP", "service", "athletiq-backend", "version", "2.0.0"));
    }

    @GetMapping("/sports")
    public ResponseEntity<List<Sport>> getSports() {
        return ResponseEntity.ok(sportRepository.findByIsActiveTrue());
    }

    @GetMapping("/sports/{sportId}/activities")
    public ResponseEntity<List<Activity>> getActivities(@PathVariable Long sportId) {
        return ResponseEntity.ok(activityRepository.findBySport_SportId(sportId));
    }
}
