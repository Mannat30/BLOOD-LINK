package com.bloodlink.bloodlink_backend.service;

import com.bloodlink.bloodlink_backend.dto.BloodAllocationRequest;
import com.bloodlink.bloodlink_backend.dto.BloodAllocationResponse;
import com.bloodlink.bloodlink_backend.entity.User;

import java.util.List;
import java.util.UUID;

public interface BloodAllocationService {

    BloodAllocationResponse allocateBlood(UUID donationId, BloodAllocationRequest request, User requester);

    List<BloodAllocationResponse> getAllAllocations(User requester);

    BloodAllocationResponse getAllocation(UUID allocationId, User requester);
}