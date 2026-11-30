package com.bloodlink.bloodlink_backend.controller;

import com.bloodlink.bloodlink_backend.dto.BloodRequestDto;
import com.bloodlink.bloodlink_backend.dto.BloodResponse;
import com.bloodlink.bloodlink_backend.entity.User;
import com.bloodlink.bloodlink_backend.service.BloodRequestService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/blood-request")
public class BloodRequestController {

    private final BloodRequestService bloodRequestService;

    public BloodRequestController(BloodRequestService bloodRequestService) {
        this.bloodRequestService = bloodRequestService;
    }

    @PostMapping
    public BloodResponse createRequest(
            @Valid @RequestBody BloodRequestDto request,
            @AuthenticationPrincipal User requester) {

        return bloodRequestService.createRequest(request, requester);
    }

    @GetMapping("/{id}")
    public BloodResponse getRequest(
            @PathVariable UUID id,
            @AuthenticationPrincipal User requester) {

        return bloodRequestService.getRequest(id, requester);
    }

    @GetMapping("/pending")
    public List<BloodResponse> getPendingRequests(
            @AuthenticationPrincipal User requester) {

        return bloodRequestService.getPendingRequests(requester);
    }

    @DeleteMapping("/{id}")
    public BloodResponse cancelRequest(
            @PathVariable UUID id,
            @AuthenticationPrincipal User requester) {

        return bloodRequestService.cancelRequest(id, requester);
    }
}