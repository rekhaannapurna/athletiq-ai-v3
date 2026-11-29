package com.athletiq.repository;

import com.athletiq.entity.CoachProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface CoachProfileRepository extends JpaRepository<CoachProfile, Long> {
    Optional<CoachProfile> findByUser_UserId(Long userId);
    Optional<CoachProfile> findByUser_Email(String email);
}
