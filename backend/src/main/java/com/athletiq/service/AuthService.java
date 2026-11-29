package com.athletiq.service;

import com.athletiq.dto.AuthDtos.*;
import com.athletiq.entity.AthleteProfile;
import com.athletiq.entity.CoachProfile;
import com.athletiq.entity.User;
import com.athletiq.exception.ApiException;
import com.athletiq.repository.AthleteProfileRepository;
import com.athletiq.repository.CoachProfileRepository;
import com.athletiq.repository.UserRepository;
import com.athletiq.security.JwtUtil;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final AthleteProfileRepository athleteProfileRepository;
    private final CoachProfileRepository coachProfileRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final NotificationService notificationService;

    public AuthService(
            UserRepository userRepository,
            AthleteProfileRepository athleteProfileRepository,
            CoachProfileRepository coachProfileRepository,
            PasswordEncoder passwordEncoder,
            JwtUtil jwtUtil,
            NotificationService notificationService
    ) {
        this.userRepository = userRepository;
        this.athleteProfileRepository = athleteProfileRepository;
        this.coachProfileRepository = coachProfileRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
        this.notificationService = notificationService;
    }

    @Transactional
    public Map<String, Object> register(RegisterRequest req) {
        String email = req.email().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmail(email)) {
            throw new ApiException(409, "An account with this email already exists.");
        }

        String role = req.role().trim().toUpperCase(Locale.ROOT);
        if (!role.equals("ATHLETE") && !role.equals("COACH") && !role.equals("ADMIN")) {
            throw new ApiException(400, "Invalid role. Supported roles: ATHLETE, COACH, ADMIN.");
        }

        User user = new User();
        user.setFullName(req.fullName().trim());
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(req.password()));
        user.setRole(role);
        user.setIsActive(true);
        user = userRepository.save(user);

        Long athleteId = null;
        Long coachId = null;
        if ("ATHLETE".equals(role)) {
            AthleteProfile ap = new AthleteProfile();
            ap.setUser(user);
            ap.setPreferredSport(req.preferredSport() != null ? req.preferredSport() : "Cricket");
            ap.setExperienceLevel(req.experienceLevel() != null ? req.experienceLevel() : "BEGINNER");
            ap.setDominantHand(req.dominantHand() != null ? req.dominantHand().toUpperCase(Locale.ROOT) : "RIGHT");
            ap.setConsentGiven(false);
            ap = athleteProfileRepository.save(ap);
            athleteId = ap.getAthleteId();
        } else if ("COACH".equals(role)) {
            CoachProfile cp = new CoachProfile();
            cp.setUser(user);
            cp.setSpecialization(req.specialization() != null ? req.specialization() : "Cricket Batting");
            cp.setQualification(req.qualification() != null ? req.qualification() : "Certified Coach");
            cp = coachProfileRepository.save(cp);
            coachId = cp.getCoachId();
        }

        notificationService.notify(
                user,
                "Welcome to ATHLETIQ AI",
                "Your " + role.toLowerCase(Locale.ROOT) + " account is ready. Complete your profile and start analyzing.",
                "REGISTRATION"
        );

        String token = jwtUtil.generateToken(user.getUserId(), user.getEmail(), user.getRole());
        return buildAuthResponse(token, user, athleteId, coachId);
    }

    public Map<String, Object> login(LoginRequest req) {
        String email = req.email().trim().toLowerCase(Locale.ROOT);
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ApiException(401, "Invalid email or password."));
        if (!Boolean.TRUE.equals(user.getIsActive())) {
            throw new ApiException(403, "Account is deactivated. Contact an administrator.");
        }
        if (!passwordEncoder.matches(req.password(), user.getPasswordHash())) {
            throw new ApiException(401, "Invalid email or password.");
        }

        Long athleteId = athleteProfileRepository.findByUser_UserId(user.getUserId())
                .map(AthleteProfile::getAthleteId).orElse(null);
        Long coachId = coachProfileRepository.findByUser_UserId(user.getUserId())
                .map(CoachProfile::getCoachId).orElse(null);

        String token = jwtUtil.generateToken(user.getUserId(), user.getEmail(), user.getRole());
        return buildAuthResponse(token, user, athleteId, coachId);
    }

    public void logout(String bearerHeader) {
        if (bearerHeader != null && bearerHeader.startsWith("Bearer ")) {
            jwtUtil.invalidate(bearerHeader.substring(7));
        }
    }

    private Map<String, Object> buildAuthResponse(String token, User user, Long athleteId, Long coachId) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("token", token);
        out.put("userId", user.getUserId());
        out.put("fullName", user.getFullName());
        out.put("email", user.getEmail());
        out.put("role", user.getRole());
        out.put("athleteId", athleteId);
        out.put("coachId", coachId);
        return out;
    }
}
