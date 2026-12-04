
package com.bloodlink.bloodlink_backend.controller;

import com.bloodlink.bloodlink_backend.Enum.Role;
import com.bloodlink.bloodlink_backend.Enum.DonorMatchStatus;
import com.bloodlink.bloodlink_backend.dto.DonorMatchResponse;
import com.bloodlink.bloodlink_backend.entity.BloodRequest;
import com.bloodlink.bloodlink_backend.entity.Donor;
import com.bloodlink.bloodlink_backend.entity.DonorMatch;
import com.bloodlink.bloodlink_backend.entity.Notification;
import com.bloodlink.bloodlink_backend.entity.User;
import com.bloodlink.bloodlink_backend.exception.ResourceNotFoundException;
import com.bloodlink.bloodlink_backend.repo.BloodRequestRepository;
import com.bloodlink.bloodlink_backend.repo.DonorMatchRepository;
import com.bloodlink.bloodlink_backend.service.MatchingService;
import com.bloodlink.bloodlink_backend.service.NotificationService;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/matching")
public class MatchingController {

    private final MatchingService matchingService;
    private final BloodRequestRepository bloodRequestRepository;
    private final DonorMatchRepository donorMatchRepository;
    private final NotificationService notificationService;

    public MatchingController(
            MatchingService matchingService,
            BloodRequestRepository bloodRequestRepository,
            DonorMatchRepository donorMatchRepository,
            NotificationService notificationService) {

        this.matchingService = matchingService;
        this.bloodRequestRepository = bloodRequestRepository;
        this.donorMatchRepository = donorMatchRepository;
        this.notificationService = notificationService;
    }

    // VALIDATE REQUEST OWNERSHIP
    private BloodRequest getOwnedRequest(
            UUID requestId,
            User requester) {

        if (requester == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Please login first"
            );
        }

        if (requester.getRole() != Role.PATIENT
                && requester.getRole() != Role.HOSPITAL
                && requester.getRole() != Role.DONOR) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Your role cannot access donor matching"
            );
        }

        BloodRequest request = bloodRequestRepository.findById(requestId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Blood Request Not Found"
                        )
                );

        if (requester.getRole() == Role.HOSPITAL) {

            if (request.getHospital() == null
                    || request.getHospital().getUser() == null
                    || !request.getHospital().getUser().getId()
                    .equals(requester.getId())) {

                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "You can only access requests belonging to your hospital"
                );
            }

        } else {

            if (request.getRequester() == null
                    || !request.getRequester().getId()
                    .equals(requester.getId())) {

                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "You can only find donors for your own blood requests"
                );
            }
        }

        return request;
    }

    // FIND ELIGIBLE DONORS
    @GetMapping("/eligible/{requestId}")
    public List<Donor> findEligibleDonors(
            @PathVariable UUID requestId,
            @AuthenticationPrincipal User requester) {

        BloodRequest request =
                getOwnedRequest(requestId, requester);

        return matchingService.findEligibleDonors(request);
    }

    // RANK DONORS - NO AUTOMATIC NOTIFICATIONS
    @PostMapping("/rank/{requestId}")
    public List<DonorMatchResponse> rankDonors(
            @PathVariable UUID requestId,
            @AuthenticationPrincipal User requester) {

        BloodRequest request =
                getOwnedRequest(requestId, requester);

        List<DonorMatch> matches =
                matchingService.rankDonors(request);

        return matches.stream()
                .map(this::convertToResponse)
                .toList();
    }

    // SELECT AND NOTIFY ONE DONOR
    @PostMapping("/notify/{matchId}")
    public Notification notifySelectedDonor(
            @PathVariable UUID matchId,
            @AuthenticationPrincipal User requester) {

        if (requester == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Please login first"
            );
        }

        DonorMatch match = donorMatchRepository.findById(matchId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Donor match not found"
                        )
                );

        // Verify request ownership
        getOwnedRequest(
                match.getBloodRequest().getId(),
                requester
        );

        // Only patient and hospital can notify donors
        if (requester.getRole() != Role.PATIENT
                && requester.getRole() != Role.HOSPITAL) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only patients and hospitals can notify donors"
            );
        }

        // Block donors who have already applied.
        // NOT_APPLIED means the donor has NOT applied yet.
        if (match.getApplicationStatus() != null
                && match.getApplicationStatus() != DonorMatchStatus.NOT_APPLIED) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This donor has already applied to the request"
            );
        }

        // Prevent duplicate notifications
        if (Boolean.TRUE.equals(match.getNotificationSent())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This donor has already been notified"
            );
        }

        // Notify only the selected donor
        return notificationService.sendNotification(match);
    }

    // CONVERT DONOR MATCH TO RESPONSE DTO
    private DonorMatchResponse convertToResponse(
            DonorMatch match) {

        Donor donor = match.getDonor();

        return new DonorMatchResponse(
                match.getId(),
                donor.getId(),
                donor.getUser().getName(),
                donor.getBloodGroup(),
                donor.getCity(),
                match.getDistanceKm(),
                match.getCompatibilityScore(),
                match.getAvailabilityScore(),
                match.getDonationHistoryScore(),
                match.getReliabilityScore(),
                match.getBloodLinkScore(),
                match.getFinalScore(),
                match.getRank(),
                match.getNotificationSent(),
                match.getAccepted()
        );
    }
}
