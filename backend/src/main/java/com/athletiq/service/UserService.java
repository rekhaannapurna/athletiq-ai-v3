package com.athletiq.service;

import com.athletiq.dto.AuthDtos.ProfileUpdateRequest;
import com.athletiq.entity.AthleteProfile;
import com.athletiq.entity.CoachProfile;
import com.athletiq.entity.User;
import com.athletiq.entity.Video;
import com.athletiq.repository.AthleteProfileRepository;
import com.athletiq.repository.CoachProfileRepository;
import com.athletiq.repository.UserRepository;
import com.athletiq.repository.VideoRepository;
import com.athletiq.security.AccessGuard;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class UserService {

    private final AccessGuard accessGuard;
    private final UserRepository userRepository;
    private final AthleteProfileRepository athleteProfileRepository;
    private final CoachProfileRepository coachProfileRepository;
    private final VideoRepository videoRepository;

    public UserService(
            AccessGuard accessGuard,
            UserRepository userRepository,
            AthleteProfileRepository athleteProfileRepository,
            CoachProfileRepository coachProfileRepository,
            VideoRepository videoRepository
    ) {
        this.accessGuard = accessGuard;
        this.userRepository = userRepository;
        this.athleteProfileRepository = athleteProfileRepository;
        this.coachProfileRepository = coachProfileRepository;
        this.videoRepository = videoRepository;
    }

    public Map<String, Object> getProfile() {
        User u = accessGuard.currentUser();
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("userId", u.getUserId());
        res.put("fullName", u.getFullName());
        res.put("email", u.getEmail());
        res.put("role", u.getRole());
        res.put("createdAt", u.getCreatedAt());

        athleteProfileRepository.findByUser_UserId(u.getUserId()).ifPresent(ap -> {
            res.put("athleteId", ap.getAthleteId());
            res.put("age", ap.getAge());
            res.put("preferredSport", ap.getPreferredSport());
            res.put("experienceLevel", ap.getExperienceLevel());
            res.put("dominantHand", ap.getDominantHand());
            res.put("heightCm", ap.getHeightCm());
            res.put("consentGiven", ap.getConsentGiven());
            res.put("consentTimestamp", ap.getConsentTimestamp());
        });

        coachProfileRepository.findByUser_UserId(u.getUserId()).ifPresent(cp -> {
            res.put("coachId", cp.getCoachId());
            res.put("specialization", cp.getSpecialization());
            res.put("qualification", cp.getQualification());
        });

        return res;
    }

    @Transactional
    public Map<String, Object> updateProfile(ProfileUpdateRequest req) {
        User u = accessGuard.currentUser();
        if (req.fullName() != null && !req.fullName().isBlank()) {
            u.setFullName(req.fullName().trim());
            userRepository.save(u);
        }

        athleteProfileRepository.findByUser_UserId(u.getUserId()).ifPresent(ap -> {
            if (req.age() != null) ap.setAge(req.age());
            if (req.preferredSport() != null) ap.setPreferredSport(req.preferredSport());
            if (req.experienceLevel() != null) ap.setExperienceLevel(req.experienceLevel());
            if (req.dominantHand() != null) ap.setDominantHand(req.dominantHand().toUpperCase());
            if (req.heightCm() != null) ap.setHeightCm(req.heightCm());
            if (Boolean.TRUE.equals(req.consentGiven()) && !Boolean.TRUE.equals(ap.getConsentGiven())) {
                ap.setConsentGiven(true);
                ap.setConsentTimestamp(LocalDateTime.now());
            }
            athleteProfileRepository.save(ap);
        });

        coachProfileRepository.findByUser_UserId(u.getUserId()).ifPresent(cp -> {
            if (req.specialization() != null) cp.setSpecialization(req.specialization());
            if (req.qualification() != null) cp.setQualification(req.qualification());
            coachProfileRepository.save(cp);
        });

        return getProfile();
    }

    @Transactional
    public Map<String, Object> deleteMyVideoAndAnalysisData() {
        AthleteProfile ap = accessGuard.currentAthlete();
        List<Video> videos = videoRepository.findByAthlete_AthleteIdOrderByUploadedAtDesc(ap.getAthleteId());
        for (Video v : videos) {
            try {
                if (v.getFilePath() != null) Files.deleteIfExists(Path.of(v.getFilePath()));
                if (v.getAnnotatedFilePath() != null) Files.deleteIfExists(Path.of(v.getAnnotatedFilePath()));
            } catch (Exception ignored) {}
        }
        videoRepository.deleteAll(videos);
        return Map.of("deletedVideos", videos.size(), "message", "All your personal videos and associated analysis records have been deleted.");
    }
}
