package com.bloodlink.bloodlink_backend.repo;

import com.bloodlink.bloodlink_backend.Enum.RequestStatus;
import com.bloodlink.bloodlink_backend.entity.BloodRequest;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface BloodRequestRepository
        extends JpaRepository<BloodRequest, UUID> {

    List<BloodRequest> findByRequester_IdAndStatus(
            UUID userId,
            RequestStatus status
    );

    Optional<BloodRequest> findByIdAndRequester_Id(
            UUID requestId,
            UUID userId
    );

    Optional<BloodRequest> findByIdAndHospital_User_Id(
            UUID requestId,
            UUID userId
    );

    List<BloodRequest> findByHospital_User_IdAndStatus(
            UUID userId,
            RequestStatus status
    );

    List<BloodRequest> findByHospital_User_IdOrderByCreatedAtDesc(
            UUID userId
    );

    List<BloodRequest> findByStatus(RequestStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select br from BloodRequest br where br.id = :id")
    Optional<BloodRequest> findByIdForUpdate(
            @Param("id") UUID id
    );
}