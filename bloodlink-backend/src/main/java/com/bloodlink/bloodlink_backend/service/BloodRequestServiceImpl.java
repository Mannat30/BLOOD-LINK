
package com.bloodlink.bloodlink_backend.service;

import com.bloodlink.bloodlink_backend.Enum.Role;
import com.bloodlink.bloodlink_backend.Enum.RequestStatus;
import com.bloodlink.bloodlink_backend.dto.BloodRequestDto;
import com.bloodlink.bloodlink_backend.dto.BloodResponse;
import com.bloodlink.bloodlink_backend.entity.BloodRequest;
import com.bloodlink.bloodlink_backend.entity.Hospital;
import com.bloodlink.bloodlink_backend.entity.Patient;
import com.bloodlink.bloodlink_backend.entity.User;
import com.bloodlink.bloodlink_backend.repo.BloodRequestRepository;
import com.bloodlink.bloodlink_backend.repo.DonorMatchRepository;
import com.bloodlink.bloodlink_backend.repo.HospitalRepository;
import com.bloodlink.bloodlink_backend.repo.PatientRepository;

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

    public BloodRequestServiceImpl(
            BloodRequestRepository bloodRequestRepository,
            PatientRepository patientRepository,
            HospitalRepository hospitalRepository,
            DonorMatchRepository donorMatchRepository) {

        this.bloodRequestRepository = bloodRequestRepository;
        this.patientRepository = patientRepository;
        this.hospitalRepository = hospitalRepository;
        this.donorMatchRepository = donorMatchRepository;
    }

    private void checkLoggedIn(User requester) {
        if (requester == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Please login first"
            );
        }
    }

    private void checkAllowedRole(User requester) {
        checkLoggedIn(requester);

        if (requester.getRole() != Role.PATIENT &&
                requester.getRole() != Role.DONOR) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You are not allowed to access blood requests"
            );
        }
    }

    @Override
    public BloodResponse createRequest(
            BloodRequestDto request,
            User requester) {

        checkAllowedRole(requester);

        if (request.getHospitalId() == null ||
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

        Hospital hospital = hospitalRepository.findById(
                request.getHospitalId()
        ).orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Hospital not found"
        ));

        if (request.getUnitsRequired() < 1 ||
                request.getUnitsRequired() > 10) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Units required must be between 1 and 10"
            );
        }

        if (!request.getRequiredBefore().isAfter(LocalDateTime.now())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Required time must be in the future"
            );
        }

        // Patient profile is OPTIONAL.
        // If it exists, associate it with the request.
        // If it does not exist, patient remains null.
        Patient patient = null;

        if (requester.getRole() == Role.PATIENT) {
            patient = patientRepository.findByUser(requester)
                    .orElse(null);
        }

        String patientName = request.getPatientName().trim();

        BloodRequest bloodRequest = new BloodRequest();

        bloodRequest.setRequester(requester);
        bloodRequest.setPatient(patient);
        bloodRequest.setPatientName(patientName);
        bloodRequest.setHospital(hospital);

        bloodRequest.setBloodGroup(request.getBloodGroup());
        bloodRequest.setUnitsRequired(request.getUnitsRequired());
        bloodRequest.setPriority(request.getPriority());
        bloodRequest.setEmergencyType(request.getEmergencyType());
        bloodRequest.setReason(request.getReason().trim());
        bloodRequest.setRequiredBefore(request.getRequiredBefore());

        bloodRequest.setStatus(RequestStatus.PENDING);
        bloodRequest.setFulfilledUnits(0);
        bloodRequest.setRemainingUnits(request.getUnitsRequired());

        bloodRequestRepository.save(bloodRequest);

        return new BloodResponse(
                bloodRequest.getId(),
                bloodRequest.getStatus(),
                "Blood Request Created Successfully"
        );
    }

    @Override
    @Transactional(readOnly = true)
    public BloodResponse getRequest(
            UUID requestId,
            User requester) {

        checkAllowedRole(requester);

        BloodRequest bloodRequest = bloodRequestRepository.findById(requestId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Blood request not found"
                ));

        if (requester.getRole() == Role.PATIENT) {

            if (!bloodRequest.getRequester().getId()
                    .equals(requester.getId())) {

                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "You cannot view another patient's request"
                );
            }

        } else {
            boolean matched = donorMatchRepository
                    .existsByDonor_User_IdAndBloodRequest_Id(
                            requester.getId(),
                            requestId
                    );

            if (!matched) {
                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "This request is not assigned to you"
                );
            }
        }

        return new BloodResponse(
                bloodRequest.getId(),
                bloodRequest.getStatus(),
                "Blood Request Found"
        );
    }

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

        } else {

            requests = bloodRequestRepository.findAll()
                    .stream()
                    .filter(request ->
                            request.getStatus() == RequestStatus.PENDING &&
                                    donorMatchRepository
                                            .existsByDonor_User_IdAndBloodRequest_Id(
                                                    requester.getId(),
                                                    request.getId()
                                            )
                    )
                    .toList();
        }

        return requests.stream()
                .map(request -> new BloodResponse(
                        request.getId(),
                        request.getStatus(),
                        "Pending Request"
                ))
                .toList();
    }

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

        bloodRequestRepository.save(bloodRequest);

        return new BloodResponse(
                bloodRequest.getId(),
                bloodRequest.getStatus(),
                "Blood Request Cancelled Successfully"
        );
    }
}
