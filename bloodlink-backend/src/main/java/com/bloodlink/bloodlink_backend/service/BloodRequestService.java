package com.bloodlink.bloodlink_backend.service;

import com.bloodlink.bloodlink_backend.dto.BloodRequestDto;
import com.bloodlink.bloodlink_backend.dto.BloodResponse;
import com.bloodlink.bloodlink_backend.entity.User;

import java.util.List;
import java.util.UUID;

public interface BloodRequestService {

    BloodResponse createRequest(
            BloodRequestDto request,
            User requester
    );

    BloodResponse getRequest(
            UUID requestId,
            User requester
    );

    List<BloodResponse> getPendingRequests(User requester);

    List<BloodResponse> getHospitalRequests(User requester);

    BloodResponse cancelRequest(
            UUID requestId,
            User requester
    );
}