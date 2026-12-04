
package com.bloodlink.bloodlink_backend.controller;

import com.bloodlink.bloodlink_backend.dto.BloodRequestDto;
import com.bloodlink.bloodlink_backend.dto.BloodResponse;
import com.bloodlink.bloodlink_backend.entity.User;
import com.bloodlink.bloodlink_backend.service.BloodRequestService;

import jakarta.validation.Valid;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/blood-request")
public class BloodRequestController {

    private final BloodRequestService bloodRequestService;

    public BloodRequestController(
            BloodRequestService bloodRequestService) {

        this.bloodRequestService = bloodRequestService;
    }

    // =====================================================
    // CREATE BLOOD REQUEST
    // =====================================================

    @PostMapping
    public BloodResponse createRequest(
            @Valid @RequestBody BloodRequestDto request,
            @AuthenticationPrincipal User requester) {

        return bloodRequestService.createRequest(
                request,
                requester
        );
    }

    // =====================================================
    // GET ALL REQUESTS FOR LOGGED-IN HOSPITAL
    // =====================================================

    @GetMapping("/hospital")
    public List<BloodResponse> getHospitalRequests(
            @AuthenticationPrincipal User requester) {

        return bloodRequestService.getHospitalRequests(requester);
    }

    // =====================================================
    // GET REQUEST BY ID
    // =====================================================

    @GetMapping("/{id}")
    public BloodResponse getRequest(
            @PathVariable UUID id,
            @AuthenticationPrincipal User requester) {

        return bloodRequestService.getRequest(
                id,
                requester
        );
    }

    // =====================================================
    // GET PENDING REQUESTS
    // =====================================================

    @GetMapping("/pending")
    public List<BloodResponse> getPendingRequests(
            @AuthenticationPrincipal User requester) {

        return bloodRequestService.getPendingRequests(requester);
    }

    // =====================================================
    // CANCEL REQUEST
    // =====================================================

    @DeleteMapping("/{id}")
    public BloodResponse cancelRequest(
            @PathVariable UUID id,
            @AuthenticationPrincipal User requester) {

        return bloodRequestService.cancelRequest(
                id,
                requester
        );
    }
}
