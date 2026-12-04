package com.bloodlink.bloodlink_backend.dto;

import com.bloodlink.bloodlink_backend.Enum.*;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class BloodResponse {

    private UUID requestId;

    // Request creator information
    private UUID requesterId;

    // Application counts
    private Integer appliedDonorCount;
    private Integer acceptedDonorCount;

    // Donor-specific response fields
    private Boolean compatibleWithCurrentUser;
    private Boolean appliedByCurrentUser;

    private DonorMatchType matchType;
    private DonorMatchStatus applicationStatus;

    // Accepted donor information
    private List<AcceptedDonorResponse> acceptedDonors;

    // Blood request information
    private RequestStatus status;
    private String message;
    private String patientName;
    private BloodGroup bloodGroup;
    private Integer unitsRequired;
    private RequestPriority priority;
    private EmergencyType emergencyType;

    // Hospital information
    private String hospitalName;
    private String hospitalAddress;

    private String reason;
    private LocalDateTime requiredBefore;
    private Integer fulfilledUnits;
    private Integer remainingUnits;
    private LocalDateTime createdAt;

    // Preserve existing 3-argument constructor
    public BloodResponse(
            UUID requestId,
            RequestStatus status,
            String message) {

        this.requestId = requestId;
        this.status = status;
        this.message = message;
    }
}