package com.athletiq.service;

import com.athletiq.entity.*;
import com.athletiq.repository.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Component
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final AthleteProfileRepository athleteProfileRepository;
    private final CoachProfileRepository coachProfileRepository;
    private final CoachAssignmentRepository coachAssignmentRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(
            UserRepository userRepository,
            AthleteProfileRepository athleteProfileRepository,
            CoachProfileRepository coachProfileRepository,
            CoachAssignmentRepository coachAssignmentRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.userRepository = userRepository;
        this.athleteProfileRepository = athleteProfileRepository;
        this.coachProfileRepository = coachProfileRepository;
        this.coachAssignmentRepository = coachAssignmentRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (userRepository.count() > 0) {
            return;
        }

        User athleteUser = createUser("Aarav Sharma", "athlete@athletiq.ai", "Athlete@123", "ATHLETE");
        AthleteProfile athlete = new AthleteProfile();
        athlete.setUser(athleteUser);
        athlete.setAge(21);
        athlete.setPreferredSport("Cricket");
        athlete.setExperienceLevel("INTERMEDIATE");
        athlete.setDominantHand("RIGHT");
        athlete.setHeightCm(178);
        athlete.setConsentGiven(true);
        athlete.setConsentTimestamp(LocalDateTime.now());
        athlete = athleteProfileRepository.save(athlete);

        User coachUser = createUser("Coach Vikram Nair", "coach@athletiq.ai", "Coach@123", "COACH");
        CoachProfile coach = new CoachProfile();
        coach.setUser(coachUser);
        coach.setSpecialization("Cricket Batting Biomechanics");
        coach.setQualification("BCCI Level-2 Certified Coach");
        coach = coachProfileRepository.save(coach);

        createUser("Platform Admin", "admin@athletiq.ai", "Admin@123", "ADMIN");

        CoachAssignment assignment = new CoachAssignment();
        assignment.setCoach(coach);
        assignment.setAthlete(athlete);
        coachAssignmentRepository.save(assignment);
    }

    private User createUser(String name, String email, String rawPassword, String role) {
        User u = new User();
        u.setFullName(name);
        u.setEmail(email);
        u.setPasswordHash(passwordEncoder.encode(rawPassword));
        u.setRole(role);
        u.setIsActive(true);
        return userRepository.save(u);
    }
}
