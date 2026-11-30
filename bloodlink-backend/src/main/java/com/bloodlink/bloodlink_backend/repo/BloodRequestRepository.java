package com.bloodlink.bloodlink_backend.repo;

import com.bloodlink.bloodlink_backend.Enum.RequestStatus;
import com.bloodlink.bloodlink_backend.entity.BloodRequest;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface BloodRequestRepository
        extends JpaRepository<BloodRequest, UUID> {

    // Patient: only their own requests
    List<BloodRequest> findByRequester_IdAndStatus(
            UUID userId,
            RequestStatus status
    );

    // Patient: retrieve only their own request
    Optional<BloodRequest> findByIdAndRequester_Id(
            UUID requestId,
            UUID userId
    );
}