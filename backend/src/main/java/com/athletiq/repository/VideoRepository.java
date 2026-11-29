package com.athletiq.repository;

import com.athletiq.entity.Video;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface VideoRepository extends JpaRepository<Video, Long> {
    List<Video> findByAthlete_AthleteIdOrderByUploadedAtDesc(Long athleteId);
}
