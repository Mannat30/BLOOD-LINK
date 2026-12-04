
package com.bloodlink.bloodlink_backend.service;

import com.bloodlink.bloodlink_backend.Enum.Role;
import com.bloodlink.bloodlink_backend.Enum.RequestStatus;
import com.bloodlink.bloodlink_backend.Enum.DonorMatchStatus;

import com.bloodlink.bloodlink_backend.dto.BloodRequestDto;
import com.bloodlink.bloodlink_backend.dto.BloodResponse;
import com.bloodlink.bloodlink_backend.dto.AcceptedDonorResponse;

import com.bloodlink.bloodlink_backend.entity.BloodRequest;
import com.bloodlink.bloodlink_backend.entity.Donor;
import com.bloodlink.bloodlink_backend.entity.DonorMatch;
import com.bloodlink.bloodlink_backend.entity.Hospital;
import com.bloodlink.bloodlink_backend.entity.Patient;
import com.bloodlink.bloodlink_backend.entity.User;

import com.bloodlink.bloodlink_backend.repo.BloodRequestRepository;
import com.bloodlink.bloodlink_backend.repo.DonorMatchRepository;
import com.bloodlink.bloodlink_backend.repo.DonorRepo;
import com.bloodlink.bloodlink_backend.repo.HospitalRepository;
import com.bloodlink.bloodlink_backend.repo.PatientRepository;

import com.bloodlink.bloodlink_backend.util.BloodCompatibilityUtil;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class BloodRequestServiceImpl implements BloodRequestService {

    private final BloodRequestRepository bloodRequestRepository;
    private final PatientRepository patientRepository;
    private final HospitalRepository hospitalRepository;
    private final DonorMatchRepository donorMatchRepository;
    private final DonorRepo donorRepo;

    public BloodRequestServiceImpl(
            BloodRequestRepository bloodRequestRepository,
            PatientRepository patientRepository,
            HospitalRepository hospitalRepository,
            DonorMatchRepository donorMatchRepository,
            DonorRepo donorRepo) {

        this.bloodRequestRepository = bloodRequestRepository;
        this.patientRepository = patientRepository;
        this.hospitalRepository = hospitalRepository;
        this.donorMatchRepository = donorMatchRepository;
        this.donorRepo = donorRepo;
    }

    // =====================================================
    // CHECK LOGIN
    // =====================================================

    private void checkLoggedIn(User requester) {

        if (requester == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Please login first"
            );
        }
    }

    // =====================================================
    // CHECK ALLOWED ROLE
    // =====================================================

    private void checkAllowedRole(User requester) {

        checkLoggedIn(requester);

        if (requester.getRole() != Role.PATIENT &&
                requester.getRole() != Role.DONOR &&
                requester.getRole() != Role.HOSPITAL) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You are not allowed to access blood requests"
            );
        }
    }

    // =====================================================
    // CONVERT ENTITY TO RESPONSE DTO
    // =====================================================

    private BloodResponse mapToResponse(
            BloodRequest request,
            String message,
            User requester) {

        BloodResponse response = new BloodResponse();

        response.setRequestId(request.getId());
        response.setStatus(request.getStatus());
        response.setMessage(message);

        if (request.getRequester() != null) {
            response.setRequesterId(
                    request.getRequester().getId()
            );
        }

        response.setPatientName(request.getPatientName());
        response.setBloodGroup(request.getBloodGroup());
        response.setUnitsRequired(request.getUnitsRequired());
        response.setPriority(request.getPriority());
        response.setEmergencyType(request.getEmergencyType());

        response.setReason(request.getReason());
        response.setRequiredBefore(request.getRequiredBefore());
        response.setFulfilledUnits(request.getFulfilledUnits());
        response.setRemainingUnits(request.getRemainingUnits());
        response.setCreatedAt(request.getCreatedAt());

        // Hospital information
        if (request.getHospital() != null) {

            Hospital hospital = request.getHospital();

            response.setHospitalName(
                    hospital.getHospitalName()
            );

            response.setHospitalAddress(
                    hospital.getCity() + ", " +
                            hospital.getState() + " - " +
                            hospital.getPincode()
            );

        } else {

            response.setHospitalName(
                    request.getManualHospitalName()
            );

            response.setHospitalAddress(
                    request.getManualHospitalAddress()
            );
        }

        // Fetch all matches for this request
        List<DonorMatch> matches =
                donorMatchRepository
                        .findByBloodRequest_IdOrderByCreatedAtDesc(
                                request.getId()
                        );

        // =================================================
        // COUNT ONLY ACTUAL DONOR APPLICATIONS
        // Exclude automatically generated NOT_APPLIED matches
        // =================================================

        long applicationCount = matches.stream()
                .filter(match ->
                        match.getApplicationStatus() != null &&
                                match.getApplicationStatus() != DonorMatchStatus.NOT_APPLIED
                )
                .count();

        response.setAppliedDonorCount(
                (int) applicationCount
        );

        // =================================================
        // ACCEPTED DONOR INFORMATION
        // Only the request creator can see this information.
        // Contact details are intentionally excluded.
        // =================================================

        boolean isRequestCreator =
                requester != null &&
                        request.getRequester() != null &&
                        request.getRequester().getId()
                                .equals(requester.getId()) &&
                        (requester.getRole() == Role.PATIENT ||
                                requester.getRole() == Role.HOSPITAL);

        if (isRequestCreator) {

            List<AcceptedDonorResponse> acceptedDonors =
                    matches.stream()
                            .filter(match ->
                                    match.getApplicationStatus()
                                            == DonorMatchStatus.ACCEPTED
                            )
                            .filter(match ->
                                    Boolean.TRUE.equals(
                                            match.getAccepted()
                                    )
                            )
                            .filter(match ->
                                    match.getDonor() != null &&
                                            match.getDonor().getUser() != null
                            )
                            .map(match -> {

                                AcceptedDonorResponse donorResponse =
                                        new AcceptedDonorResponse();

                                donorResponse.setMatchId(
                                        match.getId()
                                );

                                donorResponse.setDonorId(
                                        match.getDonor().getId()
                                );

                                donorResponse.setDonorName(
                                        match.getDonor()
                                                .getUser().getName()
                                );

                                donorResponse.setBloodGroup(
                                        match.getDonor().getBloodGroup()
                                );

                                donorResponse.setApplicationStatus(
                                        match.getApplicationStatus()
                                );

                                donorResponse.setMatchType(
                                        match.getMatchType()
                                );

                                donorResponse.setRespondedAt(
                                        match.getRespondedAt()
                                );

                                return donorResponse;
                            })
                            .toList();

            response.setAcceptedDonors(acceptedDonors);

            response.setAcceptedDonorCount(
                    acceptedDonors.size()
            );

        } else {
            response.setAcceptedDonors(List.of());
            response.setAcceptedDonorCount(0);
        }

        // =================================================
        // DONOR-SPECIFIC INFORMATION
        // =================================================

        if (requester != null &&
                requester.getRole() == Role.DONOR) {

            Donor donor = donorRepo.findByUser(requester)
                    .orElse(null);

            if (donor != null) {

                DonorMatch existingMatch =
                        donorMatchRepository
                                .findByDonor_User_IdAndBloodRequest_Id(
                                        requester.getId(),
                                        request.getId()
                                )
                                .orElse(null);

                boolean hasApplied =
                        existingMatch != null &&
                                existingMatch.getApplicationStatus() != null &&
                                existingMatch.getApplicationStatus()
                                        != DonorMatchStatus.NOT_APPLIED;

                response.setAppliedByCurrentUser(hasApplied);

                response.setCompatibleWithCurrentUser(
                        donor.getBloodGroup() != null &&
                                BloodCompatibilityUtil.isCompatible(
                                        donor.getBloodGroup(),
                                        request.getBloodGroup()
                                )
                );

                if (existingMatch != null) {

                    response.setMatchType(
                            existingMatch.getMatchType()
                    );

                    response.setApplicationStatus(
                            existingMatch.getApplicationStatus()
                    );
                }

            } else {

                response.setAppliedByCurrentUser(false);
                response.setCompatibleWithCurrentUser(false);
            }
        }

        return response;
    }

    // =====================================================
    // CREATE BLOOD REQUEST
    // =====================================================

    @Override
    public BloodResponse createRequest(
            BloodRequestDto request,
            User requester) {

        checkAllowedRole(requester);

        if (request == null ||
                request.getBloodGroup() == null ||
                request.getUnitsRequired() == null ||
                request.getEmergencyType() == null ||
                request.getPriority() == null ||
                request.getRequiredBefore() == null ||
                request.getReason() == null ||
                request.getReason().isBlank() ||
                request.getPatientName() == null ||
                request.getPatientName().isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Required request details are missing"
            );
        }

        if (request.getPatientName().trim().length() > 100) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Patient name cannot exceed 100 characters"
            );
        }

        boolean hasHospitalId =
                request.getHospitalId() != null;

        boolean hasManualName =
                request.getManualHospitalName() != null &&
                        !request.getManualHospitalName().isBlank();

        boolean hasManualAddress =
                request.getManualHospitalAddress() != null &&
                        !request.getManualHospitalAddress().isBlank();

        Hospital hospital = null;

        // =================================================
        // HOSPITAL ACCOUNT
        // Hospital users must use their registered hospital.
        // =================================================

        if (requester.getRole() == Role.HOSPITAL) {

            if (!hasHospitalId || hasManualName || hasManualAddress) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Hospital accounts must use their registered hospital"
                );
            }

            Hospital loggedInHospital =
                    hospitalRepository.findByUser(requester)
                            .orElseThrow(() -> new ResponseStatusException(
                                    HttpStatus.NOT_FOUND,
                                    "Hospital profile not found"
                            ));

            if (!loggedInHospital.getId().equals(request.getHospitalId())) {
                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "You can only create requests for your own hospital"
                );
            }

            hospital = loggedInHospital;

        } else {

            // =================================================
            // PATIENT / DONOR
            // Either select registered hospital or enter manually.
            // =================================================

            if (hasHospitalId && (hasManualName || hasManualAddress)) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Choose either a registered hospital or manual hospital details"
                );
            }

            if (hasHospitalId) {

                hospital = hospitalRepository.findById(
                        request.getHospitalId()
                ).orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Hospital not found"
                ));

            } else {

                if (!hasManualName || !hasManualAddress) {
                    throw new ResponseStatusException(
                            HttpStatus.BAD_REQUEST,
                            "Please provide both hospital/clinic name and full address"
                    );
                }

                if (request.getManualHospitalName().trim().length() > 150 ||
                        request.getManualHospitalAddress().trim().length() > 500) {

                    throw new ResponseStatusException(
                            HttpStatus.BAD_REQUEST,
                            "Hospital name or address is too long"
                    );
                }
            }
        }

        // =================================================
        // VALIDATE UNITS
        // =================================================

        if (request.getUnitsRequired() < 1 ||
                request.getUnitsRequired() > 10) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Units required must be between 1 and 10"
            );
        }

        // =================================================
        // VALIDATE REQUIRED TIME
        // =================================================

        if (!request.getRequiredBefore().isAfter(LocalDateTime.now())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Required time must be in the future"
            );
        }

        // =================================================
        // GET PATIENT PROFILE
        // =================================================

        Patient patient = null;

        if (requester.getRole() == Role.PATIENT) {
            patient = patientRepository.findByUser(requester)
                    .orElse(null);
        }

        // =================================================
        // CREATE BLOOD REQUEST
        // =================================================

        BloodRequest bloodRequest = new BloodRequest();

        bloodRequest.setRequester(requester);
        bloodRequest.setPatient(patient);

        bloodRequest.setPatientName(
                request.getPatientName().trim()
        );

        bloodRequest.setHospital(hospital);

        // Save manual hospital information if no registered
        // hospital was selected.
        if (hospital == null) {

            bloodRequest.setManualHospitalName(
                    request.getManualHospitalName().trim()
            );

            bloodRequest.setManualHospitalAddress(
                    request.getManualHospitalAddress().trim()
            );
        }

        bloodRequest.setBloodGroup(request.getBloodGroup());
        bloodRequest.setUnitsRequired(request.getUnitsRequired());
        bloodRequest.setPriority(request.getPriority());
        bloodRequest.setEmergencyType(request.getEmergencyType());

        bloodRequest.setReason(request.getReason().trim());
        bloodRequest.setRequiredBefore(request.getRequiredBefore());

        bloodRequest.setStatus(RequestStatus.PENDING);
        bloodRequest.setFulfilledUnits(0);
        bloodRequest.setRemainingUnits(request.getUnitsRequired());

        BloodRequest savedRequest =
                bloodRequestRepository.save(bloodRequest);

        return mapToResponse(
                savedRequest,
                "Blood Request Created Successfully",
                requester
        );
    }

    // =====================================================
    // GET REQUEST BY ID
    // =====================================================

    @Override
    @Transactional(readOnly = true)
    public BloodResponse getRequest(
            UUID requestId,
            User requester) {

        checkAllowedRole(requester);

        BloodRequest bloodRequest =
                bloodRequestRepository.findById(requestId)
                        .orElseThrow(() -> new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Blood request not found"
                        ));

        if (requester.getRole() == Role.PATIENT) {

            if (bloodRequest.getRequester() == null ||
                    !bloodRequest.getRequester().getId()
                            .equals(requester.getId())) {

                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "You cannot view another patient's request"
                );
            }

        } else if (requester.getRole() == Role.HOSPITAL) {

            Hospital hospital = hospitalRepository.findByUser(requester)
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND,
                            "Hospital profile not found"
                    ));

            if (bloodRequest.getHospital() == null ||
                    !bloodRequest.getHospital().getId()
                            .equals(hospital.getId())) {

                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "You cannot view another hospital's request"
                );
            }
        }

        // Donors can view open requests.
        // Application service prevents applying to their own request.

        return mapToResponse(
                bloodRequest,
                "Blood Request Found",
                requester
        );
    }

    // =====================================================
    // GET PENDING BLOOD REQUESTS
    // =====================================================

    @Override
    @Transactional(readOnly = true)
    public List<BloodResponse> getPendingRequests(User requester) {

        checkAllowedRole(requester);

        List<BloodRequest> requests;

        if (requester.getRole() == Role.PATIENT) {

            requests = bloodRequestRepository
                    .findByRequester_IdAndStatus(
                            requester.getId(),
                            RequestStatus.PENDING
                    );

        } else if (requester.getRole() == Role.DONOR) {

            requests = bloodRequestRepository.findAll()
                    .stream()
                    .filter(request ->
                            request.getStatus() == RequestStatus.PENDING ||
                                    request.getStatus() == RequestStatus.MATCHING
                    )
                    .filter(request ->
                            request.getRequester() != null &&
                                    !request.getRequester().getId()
                                            .equals(requester.getId())
                    )
                    .toList();

        } else {

            requests = bloodRequestRepository
                    .findByHospital_User_IdAndStatus(
                            requester.getId(),
                            RequestStatus.PENDING
                    );
        }

        return requests.stream()
                .map(request -> mapToResponse(
                        request,
                        "Pending Request",
                        requester
                ))
                .toList();
    }

    // =====================================================
    // GET ALL REQUESTS FOR LOGGED-IN HOSPITAL
    // =====================================================

    @Override
    @Transactional(readOnly = true)
    public List<BloodResponse> getHospitalRequests(User requester) {

        checkLoggedIn(requester);

        if (requester.getRole() != Role.HOSPITAL) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only hospitals can access their requests"
            );
        }

        List<BloodRequest> requests =
                bloodRequestRepository
                        .findByHospital_User_IdOrderByCreatedAtDesc(
                                requester.getId()
                        );

        return requests.stream()
                .map(request -> mapToResponse(
                        request,
                        "Hospital Blood Request",
                        requester
                ))
                .toList();
    }

    // =====================================================
    // CANCEL BLOOD REQUEST
    // =====================================================

    @Override
    public BloodResponse cancelRequest(
            UUID requestId,
            User requester) {

        checkLoggedIn(requester);

        if (requester.getRole() != Role.PATIENT) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only patients can cancel their own requests"
            );
        }

        BloodRequest bloodRequest =
                bloodRequestRepository.findByIdAndRequester_Id(
                        requestId,
                        requester.getId()
                ).orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Request not found or you do not own this request"
                ));

        if (bloodRequest.getStatus() != RequestStatus.PENDING) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Only pending requests can be cancelled"
            );
        }

        bloodRequest.setStatus(RequestStatus.CANCELLED);

        BloodRequest savedRequest =
                bloodRequestRepository.save(bloodRequest);

        return mapToResponse(
                savedRequest,
                "Blood Request Cancelled Successfully",
                requester
        );
    }
}
