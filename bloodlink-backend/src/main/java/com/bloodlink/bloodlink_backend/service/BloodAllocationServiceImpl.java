package com.bloodlink.bloodlink_backend.service;

import com.bloodlink.bloodlink_backend.Enum.AllocationStatus;
import com.bloodlink.bloodlink_backend.Enum.Role;
import com.bloodlink.bloodlink_backend.dto.BloodAllocationRequest;
import com.bloodlink.bloodlink_backend.dto.BloodAllocationResponse;
import com.bloodlink.bloodlink_backend.entity.*;
import com.bloodlink.bloodlink_backend.repo.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class BloodAllocationServiceImpl implements BloodAllocationService {

    private final BloodAllocationRepository bloodAllocationRepository;
    private final DonationHistoryRepository donationHistoryRepository;
    private final HospitalRepository hospitalRepository;

    public BloodAllocationServiceImpl(
            BloodAllocationRepository bloodAllocationRepository,
            DonationHistoryRepository donationHistoryRepository,
            HospitalRepository hospitalRepository) {
        this.bloodAllocationRepository = bloodAllocationRepository;
        this.donationHistoryRepository = donationHistoryRepository;
        this.hospitalRepository = hospitalRepository;
    }

    @Override
    public BloodAllocationResponse allocateBlood(
            UUID donationId,
            BloodAllocationRequest request,
            User requester) {

        requireRole(requester, Role.HOSPITAL);

        if (request == null || request.getAllocatedUnits() == null ||
                request.getAllocatedUnits() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Allocated units must be greater than 0");
        }

        Hospital hospital = hospitalRepository.findByUser(requester)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Hospital profile not found"));

        DonationHistory donation = donationHistoryRepository.findById(donationId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Donation not found"));

        if (!Boolean.TRUE.equals(donation.getSuccessful())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Only successful donations can be allocated");
        }

        BloodRequest bloodRequest = donation.getBloodRequest();
        if (!bloodRequest.getHospital().getId().equals(hospital.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "You can allocate blood only for requests belonging to your hospital");
        }

        int allocatedUnits = request.getAllocatedUnits();
        if (allocatedUnits != donation.getUnitsDonated()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "This workflow allocates the full donation amount (" +
                            donation.getUnitsDonated() + " units) in one allocation");
        }

        if (bloodAllocationRepository.existsByBloodRequestIdAndDonorId(
                bloodRequest.getId(), donation.getDonor().getId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "This donation has already been allocated");
        }

        BloodAllocation allocation = new BloodAllocation();
        allocation.setBloodRequest(bloodRequest);
        allocation.setDonor(donation.getDonor());
        allocation.setHospital(hospital);
        allocation.setAllocatedUnits(allocatedUnits);
        allocation.setStatus(AllocationStatus.ALLOCATED);

        return toResponse(bloodAllocationRepository.save(allocation));
    }

    @Override
    @Transactional(readOnly = true)
    public List<BloodAllocationResponse> getAllAllocations(User requester) {
        requireRole(requester, Role.HOSPITAL);
        return bloodAllocationRepository
                .findByHospital_User_IdOrderByAllocatedAtDesc(requester.getId())
                .stream().map(this::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public BloodAllocationResponse getAllocation(UUID allocationId, User requester) {
        requireRole(requester, Role.HOSPITAL);
        BloodAllocation allocation = bloodAllocationRepository
                .findByIdAndHospital_User_Id(allocationId, requester.getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Allocation not found"));
        return toResponse(allocation);
    }

    private BloodAllocationResponse toResponse(BloodAllocation allocation) {
        return new BloodAllocationResponse(
                allocation.getId(),
                allocation.getDonor().getId(),
                allocation.getBloodRequest().getId(),
                allocation.getHospital().getId(),
                allocation.getAllocatedUnits(),
                allocation.getStatus(),
                allocation.getAllocatedAt());
    }

    private void requireRole(User user, Role role) {
        if (user == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Please login first");
        }
        if (user.getRole() != role) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Only hospital accounts can access blood allocations");
        }
    }
}