package com.bloodlink.bloodlink_backend.controller;

import com.bloodlink.bloodlink_backend.dto.PatientRequest;
import com.bloodlink.bloodlink_backend.dto.PatientResponse;
import com.bloodlink.bloodlink_backend.entity.User;
import com.bloodlink.bloodlink_backend.service.PatientService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/patient")
public class PatientController {

    private final PatientService patientService;

    public PatientController(PatientService patientService) {
        this.patientService = patientService;
    }

    @PostMapping("/profile")
    public PatientResponse createProfile(
            @Valid @RequestBody PatientRequest request,
            @AuthenticationPrincipal User requester) {

        checkPatient(requester);

        return patientService.createProfile(
                requester.getId(),
                request
        );
    }

    @GetMapping("/profile")
    public PatientResponse getProfile(
            @AuthenticationPrincipal User requester) {

        checkPatient(requester);

        return patientService.getProfile(requester.getId());
    }

    @PutMapping("/profile")
    public PatientResponse updateProfile(
            @Valid @RequestBody PatientRequest request,
            @AuthenticationPrincipal User requester) {

        checkPatient(requester);

        return patientService.updateProfile(
                requester.getId(),
                request
        );
    }

    private void checkPatient(User requester) {

        if (requester == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Please login first"
            );
        }

        if (requester.getRole() !=
                com.bloodlink.bloodlink_backend.Enum.Role.PATIENT) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only patients can access this endpoint"
            );
        }
    }
}