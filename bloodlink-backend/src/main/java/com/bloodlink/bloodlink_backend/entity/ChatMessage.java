
package com.bloodlink.bloodlink_backend.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UuidGenerator;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(
        name = "chat_messages",
        indexes = {
                @Index(
                        name = "idx_chat_match_created",
                        columnList = "donor_match_id, created_at"
                )
        }
)
@Getter
@Setter
public class ChatMessage {

    @Id
    @UuidGenerator
    private UUID id;

    // Conversation to which this message belongs
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "donor_match_id", nullable = false)
    private DonorMatch donorMatch;

    // Actual authenticated sender
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sender_id", nullable = false)
    private User sender;

    @Column(nullable = false, length = 4000)
    private String content;

    // Message creation time
    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    // Null means the recipient has not read the message
    private LocalDateTime readAt;
}
