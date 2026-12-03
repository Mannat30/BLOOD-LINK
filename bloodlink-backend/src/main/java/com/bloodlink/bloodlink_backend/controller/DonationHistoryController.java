package com.bloodlink.bloodlink_backend.controller;

import com.bloodlink.bloodlink_backend.dto.DonationHistoryRequest;
import com.bloodlink.bloodlink_backend.dto.DonationHistoryResponse;
import com.bloodlink.bloodlink_backend.entity.User;
import com.bloodlink.bloodlink_backend.service.DonationHistoryService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/donations")
public class DonationHistoryController {

    private final DonationHistoryService donationHistoryService;

    public DonationHistoryController(DonationHistoryService donationHistoryService) {
        this.donationHistoryService = donationHistoryService;
    }

    @PostMapping("/{notificationId}")
    public DonationHistoryResponse donate(
            @PathVariable UUID notificationId,
            @Valid @RequestBody DonationHistoryRequest request,
            @AuthenticationPrincipal User requester) {
        return donationHistoryService.donate(notificationId, request, requester);
    }

    @GetMapping
    public List<DonationHistoryResponse> getAll(@AuthenticationPrincipal User requester) {
        return donationHistoryService.getAllDonations(requester);
    }

    @GetMapping("/{id}")
    public DonationHistoryResponse getOne(
            @PathVariable UUID id,
            @AuthenticationPrincipal User requester) {
        return donationHistoryService.getDonation(id, requester);
    }
}