
package com.bloodlink.bloodlink_backend.repo;

import com.bloodlink.bloodlink_backend.entity.ChatMessage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ChatMessageRepository
        extends JpaRepository<ChatMessage, UUID> {

    List<ChatMessage>
    findByDonorMatch_IdOrderByCreatedAtAsc(UUID donorMatchId);
}
