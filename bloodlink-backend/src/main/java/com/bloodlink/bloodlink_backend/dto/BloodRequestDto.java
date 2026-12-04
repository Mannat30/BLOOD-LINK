package com.bloodlink.bloodlink_backend.dto;

import com.bloodlink.bloodlink_backend.Enum.BloodGroup;
import com.bloodlink.bloodlink_backend.Enum.EmergencyType;
import com.bloodlink.bloodlink_backend.Enum.RequestPriority;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Setter
public class BloodRequestDto {

    @NotBlank
    @Size(max = 100)
    private String patientName;

    // Registered hospital selection (optional)
    private UUID hospitalId;

    // Manual hospital / clinic details (optional as a pair)
    @Size(max = 150)
    private String manualHospitalName;

    @Size(max = 500)
    private String manualHospitalAddress;

    @NotNull
    private BloodGroup bloodGroup;

    @NotNull
    @Min(1)
    private Integer unitsRequired;

    @NotNull
    private EmergencyType emergencyType;

    @NotNull
    private RequestPriority priority;

    @NotBlank
    private String reason;

    @NotNull
    private LocalDateTime requiredBefore;
}