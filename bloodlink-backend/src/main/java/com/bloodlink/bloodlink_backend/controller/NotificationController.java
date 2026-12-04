
package com.bloodlink.bloodlink_backend.controller;

import com.bloodlink.bloodlink_backend.dto.DonorApplicationRequest;
import com.bloodlink.bloodlink_backend.dto.DonorApplicationResponse;
import com.bloodlink.bloodlink_backend.entity.DonorMatch;
import com.bloodlink.bloodlink_backend.entity.Notification;
import com.bloodlink.bloodlink_backend.entity.User;
import com.bloodlink.bloodlink_backend.service.NotificationService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    // =====================================================
    // DONOR APPLIES TO A BLOOD REQUEST
    // =====================================================

    @PostMapping("/apply/{requestId}")
    public ResponseEntity<DonorApplicationResponse> applyToRequest(
            @PathVariable UUID requestId,
            @Valid @RequestBody DonorApplicationRequest application,
            @AuthenticationPrincipal User requester) {

        DonorMatch match = notificationService.applyToRequest(
                requestId, application, requester
        );

        DonorApplicationResponse response = new DonorApplicationResponse();
        response.setMatchId(match.getId());
        response.setRequestId(match.getBloodRequest().getId());
        response.setDonorId(match.getDonor().getId());
        response.setApplicationStatus(match.getApplicationStatus());
        response.setMatchType(match.getMatchType());
        response.setArrangementOffer(match.getArrangementOffer());
        response.setCreatedAt(match.getCreatedAt());

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // =====================================================
    // EXISTING REQUEST-CREATOR FINAL CONFIRMATION
    // KEEP PATIENT WORKFLOW UNCHANGED
    // =====================================================

    @PutMapping("/final-confirm/{matchId}")
    public ResponseEntity<Notification> finalConfirmApplication(
            @PathVariable UUID matchId,
            @AuthenticationPrincipal User requester) {

        return ResponseEntity.ok(
                notificationService.finalConfirmApplication(matchId, requester)
        );
    }

    // =====================================================
    // NEW: HOSPITAL SELECTS A DONOR
    // =====================================================

    @PutMapping("/hospital/select/{matchId}")
    public ResponseEntity<Notification> selectDonorByHospital(
            @PathVariable UUID matchId,
            @AuthenticationPrincipal User requester) {

        return ResponseEntity.ok(
                notificationService.selectDonorByHospital(matchId, requester)
        );
    }

    // =====================================================
    // NEW: SELECTED DONOR CONFIRMS
    // =====================================================

    @PutMapping("/{notificationId}/confirm-selection")
    public ResponseEntity<Notification> confirmHospitalSelection(
            @PathVariable UUID notificationId,
            @AuthenticationPrincipal User requester) {

        return ResponseEntity.ok(
                notificationService.confirmHospitalSelection(
                        notificationId, requester
                )
        );
    }@GetMapping("/applications/{requestId}")
    public ResponseEntity<List<DonorApplicationResponse>>
    getApplicationsForRequest(
                    @PathVariable UUID requestId,
                    @AuthenticationPrincipal User requester) {

        return ResponseEntity.ok(
                notificationService.getApplicationsForRequest(
                        requestId,
                        requester
                )
        );
    }

    // =====================================================
    // NEW: SELECTED DONOR DECLINES
    // =====================================================

    @PutMapping("/{notificationId}/decline-selection")
    public ResponseEntity<Notification> declineHospitalSelection(
            @PathVariable UUID notificationId,
            @AuthenticationPrincipal User requester) {

        return ResponseEntity.ok(
                notificationService.declineHospitalSelection(
                        notificationId, requester
                )
        );
    }

    // =====================================================
    // DONOR CONSENT TO SHARE CONTACT DETAILS
    // =====================================================

    @PutMapping("/{notificationId}/share-contact")
    public ResponseEntity<Notification> shareContactDetails(
            @PathVariable UUID notificationId,
            @AuthenticationPrincipal User requester) {

        return ResponseEntity.ok(
                notificationService.shareContactDetails(notificationId, requester)
        );
    }

    // =====================================================
    // GET ALL NOTIFICATIONS
    // =====================================================

    @GetMapping
    public ResponseEntity<List<Notification>> getAllNotifications(
            @AuthenticationPrincipal User requester) {

        return ResponseEntity.ok(
                notificationService.getAllNotifications(requester)
        );
    }

    // =====================================================
    // GET NOTIFICATION BY ID
    // =====================================================

    @GetMapping("/{id}")
    public ResponseEntity<Notification> getNotification(
            @PathVariable UUID id,
            @AuthenticationPrincipal User requester) {

        return ResponseEntity.ok(
                notificationService.getNotificationById(id, requester)
        );
    }

    // =====================================================
    // MARK NOTIFICATION AS READ
    // =====================================================

    @PutMapping("/{id}/read")
    public ResponseEntity<Notification> markAsRead(
            @PathVariable UUID id,
            @AuthenticationPrincipal User requester) {

        return ResponseEntity.ok(
                notificationService.markAsRead(id, requester)
        );
    }

    // =====================================================
    // ACCEPT DONOR APPLICATION - REQUEST CREATOR
    // =====================================================

    @PutMapping("/{id}/accept")
    public ResponseEntity<Notification> acceptRequest(
            @PathVariable UUID id,
            @AuthenticationPrincipal User requester) {

        return ResponseEntity.ok(
                notificationService.acceptRequest(id, requester)
        );
    }

    // =====================================================
    // REJECT DONOR APPLICATION - REQUEST CREATOR
    // =====================================================

    @PutMapping("/{id}/reject")
    public ResponseEntity<Notification> rejectRequest(
            @PathVariable UUID id,
            @AuthenticationPrincipal User requester) {

        return ResponseEntity.ok(
                notificationService.rejectRequest(id, requester)
        );
    }
    // =====================================================
// PATIENT-DONOR: DONOR CONFIRMS
// =====================================================

    @PutMapping("/{notificationId}/confirm-patient-donation")
    public ResponseEntity<Notification> confirmPatientDonation(
            @PathVariable UUID notificationId,
            @AuthenticationPrincipal User requester) {

        return ResponseEntity.ok(
                notificationService.confirmPatientDonation(
                        notificationId,
                        requester
                )
        );
    }

// =====================================================
// PATIENT-DONOR: DONOR DECLINES
// =====================================================

    @PutMapping("/{notificationId}/decline-patient-donation")
    public ResponseEntity<Notification> declinePatientDonation(
            @PathVariable UUID notificationId,
            @AuthenticationPrincipal User requester) {

        return ResponseEntity.ok(
                notificationService.declinePatientDonation(
                        notificationId,
                        requester
                )
        );
    }
}
