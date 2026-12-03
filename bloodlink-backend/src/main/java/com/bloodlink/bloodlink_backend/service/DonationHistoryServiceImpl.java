package com.bloodlink.bloodlink_backend.service;

import com.bloodlink.bloodlink_backend.Enum.NotificationStatus;
import com.bloodlink.bloodlink_backend.Enum.RequestStatus;
import com.bloodlink.bloodlink_backend.Enum.Role;
import com.bloodlink.bloodlink_backend.dto.DonationHistoryRequest;
import com.bloodlink.bloodlink_backend.dto.DonationHistoryResponse;
import com.bloodlink.bloodlink_backend.entity.*;
import com.bloodlink.bloodlink_backend.repo.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class DonationHistoryServiceImpl implements DonationHistoryService {

    private final DonationHistoryRepository donationHistoryRepository;
    private final NotificationRepository notificationRepository;
    private final DonorRepo donorRepo;
    private final BloodRequestRepository bloodRequestRepository;

    public DonationHistoryServiceImpl(
            DonationHistoryRepository donationHistoryRepository,
            NotificationRepository notificationRepository,
            DonorRepo donorRepo,
            BloodRequestRepository bloodRequestRepository) {
        this.donationHistoryRepository = donationHistoryRepository;
        this.notificationRepository = notificationRepository;
        this.donorRepo = donorRepo;
        this.bloodRequestRepository = bloodRequestRepository;
    }

    @Override
    public DonationHistoryResponse donate(
            UUID notificationId,
            DonationHistoryRequest request,
            User requester) {

        requireRole(requester, Role.DONOR);

        if (request == null || request.getUnitsDonated() == null ||
                request.getUnitsDonated() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Units donated must be greater than 0");
        }

        Notification notification = notificationRepository
                .findByIdAndRecipientUser_Id(notificationId, requester.getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Donation invitation not found"));

        if (notification.getStatus() != NotificationStatus.ACCEPTED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Accept the donation invitation before recording a donation");
        }

        DonorMatch match = notification.getDonorMatch();
        if (match == null || !Boolean.TRUE.equals(match.getAccepted()) ||
                !match.getDonor().getUser().getId().equals(requester.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "This invitation does not belong to the logged-in donor");
        }

        BloodRequest bloodRequest = bloodRequestRepository
                .findByIdForUpdate(match.getBloodRequest().getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Blood request not found"));

        Donor donor = donorRepo.findByUser(requester)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Donor profile not found"));

        if (bloodRequest.getStatus() == RequestStatus.COMPLETED ||
                bloodRequest.getStatus() == RequestStatus.CANCELLED ||
                bloodRequest.getStatus() == RequestStatus.EXPIRED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "This blood request is no longer accepting donations");
        }

        if (donationHistoryRepository.existsByDonor_IdAndBloodRequest_Id(
                donor.getId(), bloodRequest.getId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "A donation has already been recorded for this donor and request");
        }

        int remaining = bloodRequest.getRemainingUnits() == null
                ? bloodRequest.getUnitsRequired()
                : bloodRequest.getRemainingUnits();
        int units = request.getUnitsDonated();

        if (units > remaining) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Units donated cannot exceed remaining requested units: " + remaining);
        }

        DonationHistory donation = new DonationHistory();
        donation.setDonor(donor);
        donation.setBloodRequest(bloodRequest);
        donation.setUnitsDonated(units);
        donation.setSuccessful(true);
        DonationHistory saved = donationHistoryRepository.save(donation);

        int fulfilled = bloodRequest.getFulfilledUnits() == null
                ? 0 : bloodRequest.getFulfilledUnits();
        bloodRequest.setFulfilledUnits(fulfilled + units);
        bloodRequest.setRemainingUnits(remaining - units);
        if (remaining - units == 0) {
            bloodRequest.setStatus(RequestStatus.COMPLETED);
        } else {
            bloodRequest.setStatus(RequestStatus.IN_PROGRESS);
        }
        bloodRequestRepository.save(bloodRequest);

        donor.setLastDonationDate(LocalDate.now());
        donor.setSuccessfulDonations(valueOrZero(donor.getSuccessfulDonations()) + 1);
        donor.setTotalRequestsAccepted(valueOrZero(donor.getTotalRequestsAccepted()) + 1);
        donor.setAvailable(false);
        donorRepo.save(donor);

        return convertToResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<DonationHistoryResponse> getAllDonations(User requester) {
        requireAuthenticated(requester);
        List<DonationHistory> donations;
        switch (requester.getRole()) {
            case DONOR -> donations =
                    donationHistoryRepository.findByDonor_User_IdOrderByDonationDateDesc(requester.getId());
            case HOSPITAL -> donations =
                    donationHistoryRepository.findByBloodRequest_Hospital_User_IdOrderByDonationDateDesc(requester.getId());
            case PATIENT -> donations =
                    donationHistoryRepository.findByBloodRequest_Requester_IdOrderByDonationDateDesc(requester.getId());
            case ADMIN -> donations = donationHistoryRepository.findAll();
            default -> throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "You are not allowed to view donation history");
        }
        return donations.stream().map(this::convertToResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public DonationHistoryResponse getDonation(UUID donationId, User requester) {
        requireAuthenticated(requester);
        DonationHistory donation = switch (requester.getRole()) {
            case DONOR -> donationHistoryRepository.findByIdAndDonor_User_Id(
                    donationId, requester.getId()).orElseThrow(this::notFound);
            case HOSPITAL -> donationHistoryRepository.findByIdAndBloodRequest_Hospital_User_Id(
                    donationId, requester.getId()).orElseThrow(this::notFound);
            case PATIENT -> donationHistoryRepository.findByIdAndBloodRequest_Requester_Id(
                    donationId, requester.getId()).orElseThrow(this::notFound);
            case ADMIN -> donationHistoryRepository.findById(donationId).orElseThrow(this::notFound);
            default -> throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "You are not allowed to view this donation");
        };
        return convertToResponse(donation);
    }

    private DonationHistoryResponse convertToResponse(DonationHistory donation) {
        DonationHistoryResponse response = new DonationHistoryResponse();
        response.setDonationId(donation.getId());
        response.setDonorId(donation.getDonor().getId());
        response.setRequestId(donation.getBloodRequest().getId());
        response.setUnitsDonated(donation.getUnitsDonated());
        response.setDonationDate(donation.getDonationDate());
        response.setSuccessful(donation.getSuccessful());
        return response;
    }

    private int valueOrZero(Integer value) {
        return value == null ? 0 : value;
    }

    private void requireRole(User user, Role role) {
        requireAuthenticated(user);
        if (user.getRole() != role) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Only donors can record donations");
        }
    }

    private void requireAuthenticated(User user) {
        if (user == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Please login first");
        }
    }

    private ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Donation not found");
    }
}