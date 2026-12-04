
package com.bloodlink.bloodlink_backend.service;

import com.bloodlink.bloodlink_backend.dto.ChatMessageResponse;
import com.bloodlink.bloodlink_backend.dto.ContactSharingResponse;
import com.bloodlink.bloodlink_backend.entity.ChatMessage;
import com.bloodlink.bloodlink_backend.entity.DonorMatch;
import com.bloodlink.bloodlink_backend.entity.User;
import com.bloodlink.bloodlink_backend.repo.ChatMessageRepository;
import com.bloodlink.bloodlink_backend.repo.DonorMatchRepository;

import jakarta.persistence.EntityNotFoundException;

import lombok.RequiredArgsConstructor;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class ChatService {

    private final ChatMessageRepository chatMessageRepository;
    private final DonorMatchRepository donorMatchRepository;

    // =====================================================
    // GET CHAT MESSAGES
    // =====================================================

    @Transactional(readOnly = true)
    public List<ChatMessageResponse> getMessages(
            UUID matchId,
            User currentUser) {

        DonorMatch match = getAuthorizedMatch(matchId, currentUser);

        return chatMessageRepository
                .findByDonorMatch_IdOrderByCreatedAtAsc(match.getId())
                .stream()
                .map(this::toResponse)
                .toList();
    }

    public void assertCanAccessConversation(
            UUID matchId,
            User currentUser) {

        getAuthorizedMatch(matchId, currentUser);
    }


    // =
    //public void assertCanAccessConversation(
    //        UUID matchId,
    //        User currentUser) {
    //
    //    getAuthorizedMatch(matchId, currentUser);
    //}====================================================
    // SEND MESSAGE
    // =====================================================

    public ChatMessageResponse sendMessage(
            UUID matchId,
            String content,
            User currentUser) {

        DonorMatch match = getAuthorizedMatch(matchId, currentUser);

        if (content == null || content.isBlank()) {
            throw new IllegalArgumentException(
                    "Message cannot be empty"
            );
        }

        if (content.length() > 4000) {
            throw new IllegalArgumentException(
                    "Message cannot exceed 4000 characters"
            );
        }

        ChatMessage message = new ChatMessage();

        message.setDonorMatch(match);

        // Sender is always taken from authenticated user.
        message.setSender(currentUser);

        message.setContent(content.trim());

        ChatMessage savedMessage =
                chatMessageRepository.save(message);

        return toResponse(savedMessage);
    }

    // =====================================================
    // DONOR CONSENT
    // =====================================================

    public ContactSharingResponse donorConsent(
            UUID matchId,
            User currentUser) {

        DonorMatch match = getAuthorizedMatch(matchId, currentUser);

        UUID donorUserId =
                match.getDonor().getUser().getId();

        if (!donorUserId.equals(currentUser.getId())) {
            throw new AccessDeniedException(
                    "Only the confirmed donor can give donor consent"
            );
        }

        match.setContactSharingConsent(true);

        donorMatchRepository.save(match);

        return getContactSharingStatus(match, currentUser);
    }

    // =====================================================
    // REQUESTER CONSENT
    // =====================================================

    public ContactSharingResponse requesterConsent(
            UUID matchId,
            User currentUser) {

        DonorMatch match = getAuthorizedMatch(matchId, currentUser);

        UUID requesterId =
                match.getBloodRequest().getRequester().getId();

        if (!requesterId.equals(currentUser.getId())) {
            throw new AccessDeniedException(
                    "Only the original requester can give requester consent"
            );
        }

        match.setRequesterContactSharingConsent(true);

        donorMatchRepository.save(match);

        return getContactSharingStatus(match, currentUser);
    }

    // =====================================================
    // GET CONTACT SHARING STATUS
    // =====================================================

    @Transactional(readOnly = true)
    public ContactSharingResponse getContactSharingStatus(
            UUID matchId,
            User currentUser) {

        DonorMatch match = getAuthorizedMatch(matchId, currentUser);

        return getContactSharingStatus(match, currentUser);
    }

    private ContactSharingResponse getContactSharingStatus(
            DonorMatch match,
            User currentUser) {

        boolean donorConsent =
                Boolean.TRUE.equals(match.getContactSharingConsent());

        boolean requesterConsent =
                Boolean.TRUE.equals(
                        match.getRequesterContactSharingConsent()
                );

        boolean mutualConsent =
                donorConsent && requesterConsent;

        // Never reveal either phone number before mutual consent.
        String donorPhone = null;
        String requesterPhone = null;

        if (mutualConsent) {

            donorPhone =
                    match.getDonor().getUser().getPhoneNumber();

            requesterPhone =
                    match.getBloodRequest()
                            .getRequester()
                            .getPhoneNumber();
        }

        return new ContactSharingResponse(
                donorConsent,
                requesterConsent,
                mutualConsent,
                donorPhone,
                requesterPhone
        );
    }

    // =====================================================
    // AUTHORIZATION AND CONFIRMATION
    // =====================================================

    private DonorMatch getAuthorizedMatch(
            UUID matchId,
            User currentUser) {

        DonorMatch match = donorMatchRepository.findById(matchId)
                .orElseThrow(() ->
                        new EntityNotFoundException(
                                "Donor match not found"
                        )
                );

        UUID donorUserId =
                match.getDonor().getUser().getId();

        UUID requesterUserId =
                match.getBloodRequest().getRequester().getId();

        boolean isDonor =
                donorUserId.equals(currentUser.getId());

        boolean isRequester =
                requesterUserId.equals(currentUser.getId());

        if (!isDonor && !isRequester) {
            throw new AccessDeniedException(
                    "You are not a participant in this conversation"
            );
        }

        boolean patientConfirmation =
                Boolean.TRUE.equals(match.getFinalConfirmed());

        boolean hospitalConfirmation =
                Boolean.TRUE.equals(match.getSelectedByHospital())
                        && match.getDonorConfirmationStatus()
                        == com.bloodlink.bloodlink_backend.Enum
                        .DonorConfirmationStatus.CONFIRMED;

        if (!patientConfirmation && !hospitalConfirmation) {
            throw new AccessDeniedException(
                    "Chat is available only after donor confirmation"
            );
        }

        return match;
    }

    // =====================================================
    // ENTITY TO RESPONSE DTO
    // =====================================================

    private ChatMessageResponse toResponse(ChatMessage message) {

        return new ChatMessageResponse(
                message.getId(),
                message.getSender().getId(),
                message.getSender().getName(),
                message.getContent(),
                message.getCreatedAt(),
                message.getReadAt()
        );
    }
}
