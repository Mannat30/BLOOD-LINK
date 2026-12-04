
package com.bloodlink.bloodlink_backend.dto;

import java.time.LocalDateTime;
import java.util.UUID;

public record ChatMessageResponse(
        UUID id,
        UUID senderId,
        String senderName,
        String content,
        LocalDateTime createdAt,
        LocalDateTime readAt
) {}
