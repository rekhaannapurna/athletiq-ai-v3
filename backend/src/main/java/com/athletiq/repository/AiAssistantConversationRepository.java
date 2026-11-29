package com.athletiq.repository;

import com.athletiq.entity.AiAssistantConversation;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface AiAssistantConversationRepository extends JpaRepository<AiAssistantConversation, Long> {
    List<AiAssistantConversation> findByAthlete_AthleteIdOrderByCreatedAtDesc(Long athleteId);
}
