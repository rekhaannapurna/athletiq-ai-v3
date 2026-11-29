package com.athletiq.service;

import com.athletiq.entity.*;
import com.athletiq.exception.ApiException;
import com.athletiq.repository.*;
import com.athletiq.security.AccessGuard;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.*;

@Service
public class PracticeService {

    private final PracticeDrillRepository drillRepository;
    private final AthleteDrillProgressRepository progressRepository;
    private final PracticeExperimentRepository experimentRepository;
    private final TimelineService timelineService;
    private final AccessGuard accessGuard;

    public PracticeService(
            PracticeDrillRepository drillRepository,
            AthleteDrillProgressRepository progressRepository,
            PracticeExperimentRepository experimentRepository,
            TimelineService timelineService,
            AccessGuard accessGuard
    ) {
        this.drillRepository = drillRepository;
        this.progressRepository = progressRepository;
        this.experimentRepository = experimentRepository;
        this.timelineService = timelineService;
        this.accessGuard = accessGuard;
    }

    public List<PracticeDrill> listVerifiedDrills(Long focusAreaId) {
        if (focusAreaId != null) {
            return drillRepository.findByFocusArea_FocusAreaIdAndIsVerifiedTrue(focusAreaId);
        }
        return drillRepository.findByIsVerifiedTrue();
    }

    @Transactional
    public Map<String, Object> logDrillCompletion(
            Long drillId,
            Long experimentId,
            LocalDate practiceDate,
            Integer completedSets,
            Integer completedReps,
            Integer durationMinutes,
            String notes
    ) {
        AthleteProfile athlete = accessGuard.currentAthlete();
        PracticeDrill drill = drillRepository.findById(drillId)
                .orElseThrow(() -> new ApiException(404, "Practice drill not found."));

        PracticeExperiment exp = null;
        if (experimentId != null) {
            exp = experimentRepository.findById(experimentId)
                    .orElseThrow(() -> new ApiException(404, "Experiment not found."));
            if (!exp.getAthlete().getAthleteId().equals(athlete.getAthleteId())) {
                throw new ApiException(403, "Experiment belongs to another athlete.");
            }
        }

        AthleteDrillProgress progress = new AthleteDrillProgress();
        progress.setAthlete(athlete);
        progress.setExperiment(exp);
        progress.setDrill(drill);
        progress.setPracticeDate(practiceDate != null ? practiceDate : LocalDate.now());
        progress.setCompletedSets(completedSets != null ? completedSets : drill.getSets());
        progress.setCompletedReps(completedReps != null ? completedReps : drill.getRepetitions());
        progress.setDurationMinutes(durationMinutes != null ? durationMinutes : drill.getDurationMinutes());
        progress.setNotes(notes);
        progress.setCompleted(true);
        progress = progressRepository.save(progress);

        timelineService.recordMilestone(
                athlete,
                "DRILL_COMPLETED",
                "Completed Drill: " + drill.getName(),
                progress.getCompletedSets() + " sets x " + progress.getCompletedReps() + " reps (" + progress.getDurationMinutes() + " min)"
                        + (notes != null && !notes.isBlank() ? " — " + notes : ""),
                null,
                exp != null ? exp.getExperimentId() : null
        );

        return toDto(progress);
    }

    public Map<String, Object> getPlannerSummary(Long requestedAthleteId) {
        AthleteProfile athlete = accessGuard.resolveAuthorizedAthlete(requestedAthleteId);
        List<AthleteDrillProgress> logs = progressRepository
                .findByAthlete_AthleteIdOrderByPracticeDateDescLoggedAtDesc(athlete.getAthleteId());
        List<PracticeExperiment> activeExperiments = experimentRepository
                .findByAthlete_AthleteIdOrderByCreatedAtDesc(athlete.getAthleteId())
                .stream().filter(e -> !"EVALUATED".equals(e.getStatus())).toList();

        // Build calendar map (date -> count & total minutes)
        Map<String, Map<String, Object>> calendar = new LinkedHashMap<>();
        for (AthleteDrillProgress p : logs) {
            String d = p.getPracticeDate().toString();
            calendar.computeIfAbsent(d, k -> new LinkedHashMap<>(Map.of("date", d, "drillsCompleted", 0, "totalMinutes", 0)));
            Map<String, Object> day = calendar.get(d);
            day.put("drillsCompleted", (Integer) day.get("drillsCompleted") + 1);
            day.put("totalMinutes", (Integer) day.get("totalMinutes") + p.getDurationMinutes());
        }

        List<PracticeDrill> recommendedDrills = activeExperiments.isEmpty()
                ? drillRepository.findByIsVerifiedTrue()
                : drillRepository.findByFocusArea_FocusAreaIdAndIsVerifiedTrue(activeExperiments.get(0).getFocusArea().getFocusAreaId());

        return Map.of(
                "athleteId", athlete.getAthleteId(),
                "todayDate", LocalDate.now().toString(),
                "recommendedDrills", recommendedDrills,
                "history", logs.stream().map(this::toDto).toList(),
                "calendar", calendar.values(),
                "totalCompletedDrills", logs.size()
        );
    }

    private Map<String, Object> toDto(AthleteDrillProgress p) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("progressId", p.getProgressId());
        map.put("drillId", p.getDrill().getDrillId());
        map.put("drillName", p.getDrill().getName());
        map.put("focusAreaTitle", p.getDrill().getFocusArea().getTitle());
        map.put("linkedMetricName", p.getDrill().getLinkedMetricName());
        map.put("experimentId", p.getExperiment() != null ? p.getExperiment().getExperimentId() : null);
        map.put("practiceDate", p.getPracticeDate());
        map.put("completedSets", p.getCompletedSets());
        map.put("completedReps", p.getCompletedReps());
        map.put("durationMinutes", p.getDurationMinutes());
        map.put("notes", p.getNotes());
        map.put("loggedAt", p.getLoggedAt());
        return map;
    }
}
