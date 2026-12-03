package com.bloodlink.bloodlink_backend.controller;

import com.bloodlink.bloodlink_backend.dto.BloodAllocationRequest;
import com.bloodlink.bloodlink_backend.dto.BloodAllocationResponse;
import com.bloodlink.bloodlink_backend.entity.User;
import com.bloodlink.bloodlink_backend.service.BloodAllocationService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/blood-allocation")
public class BloodAllocationController {

    private final BloodAllocationService bloodAllocationService;

    public BloodAllocationController(BloodAllocationService bloodAllocationService) {
        this.bloodAllocationService = bloodAllocationService;
    }

    @PostMapping("/{donationId}")
    public BloodAllocationResponse allocateBlood(
            @PathVariable UUID donationId,
            @Valid @RequestBody BloodAllocationRequest request,
            @AuthenticationPrincipal User requester) {
        return bloodAllocationService.allocateBlood(donationId, request, requester);
    }

    @GetMapping
    public List<BloodAllocationResponse> getAll(@AuthenticationPrincipal User requester) {
        return bloodAllocationService.getAllAllocations(requester);
    }

    @GetMapping("/{id}")
    public BloodAllocationResponse getOne(
            @PathVariable UUID id,
            @AuthenticationPrincipal User requester) {
        return bloodAllocationService.getAllocation(id, requester);
    }
}