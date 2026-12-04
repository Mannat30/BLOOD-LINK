package com.bloodlink.bloodlink_backend.repo;

import com.bloodlink.bloodlink_backend.entity.DonationHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DonationHistoryRepository extends JpaRepository<DonationHistory, UUID> {

    boolean existsByDonor_IdAndBloodRequest_Id(UUID donorId, UUID bloodRequestId);

    List<DonationHistory> findByDonor_User_IdOrderByDonationDateDesc(UUID userId);

    List<DonationHistory> findByBloodRequest_Hospital_User_IdOrderByDonationDateDesc(UUID userId);

    List<DonationHistory> findByBloodRequest_Requester_IdOrderByDonationDateDesc(UUID userId);

    Optional<DonationHistory> findByIdAndDonor_User_Id(UUID id, UUID userId);

    Optional<DonationHistory> findByIdAndBloodRequest_Hospital_User_Id(UUID id, UUID userId);

    Optional<DonationHistory> findByIdAndBloodRequest_Requester_Id(UUID id, UUID userId);
}