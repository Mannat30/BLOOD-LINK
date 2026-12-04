
package com.bloodlink.bloodlink_backend.repo;

import com.bloodlink.bloodlink_backend.entity.Notification;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface NotificationRepository
        extends JpaRepository<Notification, UUID> {

    List<Notification> findByRecipientUser_IdOrderByCreatedAtDesc(
            UUID userId
    );

    Optional<Notification> findByIdAndRecipientUser_Id(
            UUID id,
            UUID userId
    );

    Optional<Notification>
    findFirstByDonorMatch_IdAndRecipientUser_IdOrderByCreatedAtDesc(
            UUID donorMatchId,
            UUID userId
    );
}
