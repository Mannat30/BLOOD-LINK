
package com.bloodlink.bloodlink_backend.repo;

import com.bloodlink.bloodlink_backend.Enum.DonorMatchStatus;
import com.bloodlink.bloodlink_backend.entity.DonorMatch;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DonorMatchRepository
        extends JpaRepository<DonorMatch, UUID> {

    List<DonorMatch> findByBloodRequestIdOrderByRankAsc(
            UUID bloodRequestId
    );

    Optional<DonorMatch> findByDonor_User_IdAndBloodRequest_Id(
            UUID userId,
            UUID bloodRequestId
    );
    List<DonorMatch>
    findByBloodRequest_IdAndApplicationStatusInOrderByCreatedAtDesc(
            UUID bloodRequestId,
            Collection<DonorMatchStatus> statuses
    );

    List<DonorMatch> findByBloodRequestIdAndAcceptedTrueOrderByRespondedAtAsc(
            UUID bloodRequestId
    );

    boolean existsByDonor_User_IdAndBloodRequest_Id(
            UUID userId,
            UUID bloodRequestId
    );

    boolean existsByBloodRequest_IdAndDonor_Id(
            UUID bloodRequestId,
            UUID donorId
    );

    Optional<DonorMatch> findByBloodRequest_IdAndDonor_Id(
            UUID bloodRequestId,
            UUID donorId
    );

    List<DonorMatch> findByBloodRequest_IdOrderByCreatedAtDesc(
            UUID bloodRequestId
    );

    List<DonorMatch> findByBloodRequest_IdAndApplicationStatusOrderByCreatedAtDesc(
            UUID bloodRequestId,
            DonorMatchStatus status
    );

    List<DonorMatch> findByDonor_User_IdOrderByCreatedAtDesc(
            UUID userId
    );

    // Find a donor selected by the hospital who has not responded yet.
    Optional<DonorMatch>
    findFirstByBloodRequest_IdAndSelectedByHospitalTrueAndDonorConfirmationStatus(
            UUID bloodRequestId,
            com.bloodlink.bloodlink_backend.Enum.DonorConfirmationStatus status
    );
}
