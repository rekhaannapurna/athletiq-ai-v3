package com.athletiq.security;

import com.athletiq.entity.AthleteProfile;
import com.athletiq.entity.CoachProfile;
import com.athletiq.entity.User;
import com.athletiq.exception.ApiException;
import com.athletiq.repository.AthleteProfileRepository;
import com.athletiq.repository.CoachAssignmentRepository;
import com.athletiq.repository.CoachProfileRepository;
import com.athletiq.repository.UserRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
public class AccessGuard {

    private final UserRepository userRepository;
    private final AthleteProfileRepository athleteProfileRepository;
    private final CoachProfileRepository coachProfileRepository;
    private final CoachAssignmentRepository coachAssignmentRepository;

    public AccessGuard(
            UserRepository userRepository,
            AthleteProfileRepository athleteProfileRepository,
            CoachProfileRepository coachProfileRepository,
            CoachAssignmentRepository coachAssignmentRepository
    ) {
        this.userRepository = userRepository;
        this.athleteProfileRepository = athleteProfileRepository;
        this.coachProfileRepository = coachProfileRepository;
        this.coachAssignmentRepository = coachAssignmentRepository;
    }

    public User currentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getPrincipal())) {
            throw new ApiException(401, "Authentication required.");
        }
        return userRepository.findByEmail(auth.getName())
                .orElseThrow(() -> new ApiException(401, "Authenticated user record not found."));
    }

    public AthleteProfile currentAthlete() {
        User u = currentUser();
        return athleteProfileRepository.findByUser_UserId(u.getUserId())
                .orElseThrow(() -> new ApiException(403, "Athlete profile required."));
    }

    public CoachProfile currentCoach() {
        User u = currentUser();
        return coachProfileRepository.findByUser_UserId(u.getUserId())
                .orElseThrow(() -> new ApiException(403, "Coach profile required."));
    }

    public AthleteProfile resolveAuthorizedAthlete(Long requestedAthleteId) {
        User u = currentUser();
        if ("ATHLETE".equals(u.getRole())) {
            AthleteProfile own = athleteProfileRepository.findByUser_UserId(u.getUserId())
                    .orElseThrow(() -> new ApiException(404, "Athlete profile not found."));
            if (requestedAthleteId != null && !own.getAthleteId().equals(requestedAthleteId)) {
                throw new ApiException(403, "Forbidden: cannot access another athlete's records.");
            }
            return own;
        }
        if ("COACH".equals(u.getRole())) {
            if (requestedAthleteId == null) {
                throw new ApiException(400, "athleteId is required for coach access.");
            }
            CoachProfile coach = coachProfileRepository.findByUser_UserId(u.getUserId())
                    .orElseThrow(() -> new ApiException(403, "Coach profile not found."));
            if (!coachAssignmentRepository.existsByCoach_CoachIdAndAthlete_AthleteId(coach.getCoachId(), requestedAthleteId)) {
                throw new ApiException(403, "Forbidden: athlete is not assigned to this coach.");
            }
            return athleteProfileRepository.findById(requestedAthleteId)
                    .orElseThrow(() -> new ApiException(404, "Athlete not found."));
        }
        if ("ADMIN".equals(u.getRole())) {
            if (requestedAthleteId == null) {
                throw new ApiException(400, "athleteId is required.");
            }
            return athleteProfileRepository.findById(requestedAthleteId)
                    .orElseThrow(() -> new ApiException(404, "Athlete not found."));
        }
        throw new ApiException(403, "Unauthorized role.");
    }

    public void assertCanAccessAthlete(Long athleteId) {
        resolveAuthorizedAthlete(athleteId);
    }
}
