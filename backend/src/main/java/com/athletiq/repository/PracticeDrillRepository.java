package com.athletiq.repository;

import com.athletiq.entity.PracticeDrill;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface PracticeDrillRepository extends JpaRepository<PracticeDrill, Long> {
    List<PracticeDrill> findByFocusArea_FocusAreaIdAndIsVerifiedTrue(Long focusAreaId);
    List<PracticeDrill> findByIsVerifiedTrue();
}
