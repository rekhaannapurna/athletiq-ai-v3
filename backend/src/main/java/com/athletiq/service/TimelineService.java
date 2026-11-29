package com.athletiq.service;

import com.athletiq.entity.AthleteMilestone;
import com.athletiq.entity.AthleteProfile;
import com.athletiq.repository.AthleteMilestoneRepository;
import com.athletiq.security.AccessGuard;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class TimelineService {

    private final AthleteMilestoneRepository milestoneRepository;
    private final AccessGuard accessGuard;

    public TimelineService(AthleteMilestoneRepository milestoneRepository, AccessGuard accessGuard) {
        this.milestoneRepository = milestoneRepository;
        this.accessGuard = accessGuard;
    }

    public List<Map<String, Object>> getTimeline(Long requestedAthleteId) {
        AthleteProfile athlete = accessGuard.resolveAuthorizedAthlete(requestedAthleteId);
        return milestoneRepository.findByAthlete_AthleteIdOrderByOccurredAtDesc(athlete.getAthleteId())
                .stream()
                .map(m -> {
                    Map<String, Object> item = new java.util.LinkedHashMap<>();
                    item.put("milestoneId", m.getMilestoneId());
                    item.put("eventType", m.getEventType());
                    item.put("title", m.getTitle());
                    item.put("description", m.getDescription());
                    item.put("relatedAnalysisId", m.getRelatedAnalysisId());
                    item.put("relatedExperimentId", m.getRelatedExperimentId());
                    item.put("occurredAt", m.getOccurredAt());
                    return item;
                }).toList();
    }

    public void recordMilestone(
            AthleteProfile athlete,
            String eventType,
            String title,
            String description,
            Long analysisId,
            Long experimentId
    ) {
        AthleteMilestone ms = new AthleteMilestone();
        ms.setAthlete(athlete);
        ms.setEventType(eventType);
        ms.setTitle(title);
        ms.setDescription(description);
        ms.setRelatedAnalysisId(analysisId);
        ms.setRelatedExperimentId(experimentId);
        milestoneRepository.save(ms);
    }
}
