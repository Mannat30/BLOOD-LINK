
package com.bloodlink.bloodlink_backend.controller;

import com.bloodlink.bloodlink_backend.dto.ChatMessageRequest;
import com.bloodlink.bloodlink_backend.dto.ChatMessageResponse;
import com.bloodlink.bloodlink_backend.dto.ContactSharingResponse;
import com.bloodlink.bloodlink_backend.entity.User;
import com.bloodlink.bloodlink_backend.service.ChatService;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/chat")
@RequiredArgsConstructor
public class ChatController {

    private final ChatService chatService;

    // ================================================
    // GET CHAT MESSAGES
    // ================================================

    @GetMapping("/{matchId}/messages")
    public List<ChatMessageResponse> getMessages(
            @PathVariable UUID matchId,
            @AuthenticationPrincipal User currentUser) {

        return chatService.getMessages(matchId, currentUser);
    }

    // ================================================
    // SEND MESSAGE
    // ================================================

    @PostMapping("/{matchId}/messages")
    @ResponseStatus(HttpStatus.CREATED)
    public ChatMessageResponse sendMessage(
            @PathVariable UUID matchId,
            @Valid @RequestBody ChatMessageRequest request,
            @AuthenticationPrincipal User currentUser) {

        return chatService.sendMessage(
                matchId,
                request.content(),
                currentUser
        );
    }

    // ================================================
    // DONOR GIVES PHONE-SHARING CONSENT
    // ================================================

    @PostMapping("/{matchId}/consent/donor")
    public ContactSharingResponse donorConsent(
            @PathVariable UUID matchId,
            @AuthenticationPrincipal User currentUser) {

        return chatService.donorConsent(matchId, currentUser);
    }

    // ================================================
    // REQUESTER GIVES PHONE-SHARING CONSENT
    // ================================================

    @PostMapping("/{matchId}/consent/requester")
    public ContactSharingResponse requesterConsent(
            @PathVariable UUID matchId,
            @AuthenticationPrincipal User currentUser) {

        return chatService.requesterConsent(matchId, currentUser);
    }

    // ================================================
    // GET PHONE-SHARING STATUS
    // ================================================

    @GetMapping("/{matchId}/consent")
    public ContactSharingResponse getConsentStatus(
            @PathVariable UUID matchId,
            @AuthenticationPrincipal User currentUser) {

        return chatService.getContactSharingStatus(
                matchId,
                currentUser
        );
    }
}
