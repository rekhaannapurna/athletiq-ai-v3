package com.athletiq.repository;

import com.athletiq.entity.Activity;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ActivityRepository extends JpaRepository<Activity, Long> {
    List<Activity> findBySport_SportId(Long sportId);
}
