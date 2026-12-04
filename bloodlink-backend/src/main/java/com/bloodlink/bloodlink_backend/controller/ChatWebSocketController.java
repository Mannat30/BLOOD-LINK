
package com.bloodlink.bloodlink_backend.controller;

import com.bloodlink.bloodlink_backend.dto.ChatMessageRequest;
import com.bloodlink.bloodlink_backend.dto.ChatMessageResponse;
import com.bloodlink.bloodlink_backend.entity.User;
import com.bloodlink.bloodlink_backend.service.ChatService;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;

import java.security.Principal;
import java.util.UUID;

@Controller
@RequiredArgsConstructor
public class ChatWebSocketController {

    private final ChatService chatService;
    private final SimpMessagingTemplate messagingTemplate;

    @MessageMapping("/chat/{matchId}")
    public void sendMessage(
            @DestinationVariable UUID matchId,
            ChatMessageRequest request,
            Principal principal) {

        if (!(principal instanceof Authentication authentication)
                || !(authentication.getPrincipal() instanceof User user)) {
            throw new SecurityException("User is not authenticated");
        }

        // Save the message after checking conversation access.
        ChatMessageResponse savedMessage =
                chatService.sendMessage(matchId, request.content(), user);

        // Broadcast the saved message to both participants.
        messagingTemplate.convertAndSend(
                "/topic/chat/" + matchId,
                savedMessage
        );
    }
}
