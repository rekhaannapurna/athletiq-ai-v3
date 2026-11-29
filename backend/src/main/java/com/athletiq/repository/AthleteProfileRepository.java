package com.athletiq.repository;

import com.athletiq.entity.AthleteProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface AthleteProfileRepository extends JpaRepository<AthleteProfile, Long> {
    Optional<AthleteProfile> findByUser_UserId(Long userId);
    Optional<AthleteProfile> findByUser_Email(String email);
}
