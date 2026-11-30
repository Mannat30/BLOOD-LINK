
package com.bloodlink.bloodlink_backend.service;

import com.bloodlink.bloodlink_backend.Enum.Role;
import com.bloodlink.bloodlink_backend.dto.PatientRequest;
import com.bloodlink.bloodlink_backend.dto.PatientResponse;
import com.bloodlink.bloodlink_backend.entity.Patient;
import com.bloodlink.bloodlink_backend.entity.User;
import com.bloodlink.bloodlink_backend.repo.PatientRepository;
import com.bloodlink.bloodlink_backend.repo.Userrepo;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.UUID;

@Service
@Transactional
public class PatientServiceImpl implements PatientService {

    private final PatientRepository patientRepository;
    private final Userrepo userRepository;

    public PatientServiceImpl(
            PatientRepository patientRepository,
            Userrepo userRepository) {

        this.patientRepository = patientRepository;
        this.userRepository = userRepository;
    }

    // ==========================================
    // GET PATIENT PROFILE
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public PatientResponse getProfile(UUID userId) {

        User user = userRepository.findById(userId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "User not found"
                        )
                );

        if (user.getRole() != Role.PATIENT) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only patients can access patient profiles"
            );
        }

        Patient patient = patientRepository.findByUser(user)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Patient profile not found. Please create your profile."
                        )
                );

        return mapToResponse(patient);
    }

    // ==========================================
    // CREATE PATIENT PROFILE
    // ==========================================

    @Override
    public PatientResponse createProfile(
            UUID userId,
            PatientRequest request) {

        User user = userRepository.findById(userId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "User not found"
                        )
                );

        if (user.getRole() != Role.PATIENT) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only patients can create patient profiles"
            );
        }

        if (patientRepository.existsByUser(user)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Patient profile already exists"
            );
        }

        validatePatientRequest(request);

        Patient patient = new Patient();

        patient.setUser(user);
        patient.setBloodGroup(request.getBloodGroup());
        patient.setGender(request.getGender());
        patient.setDateOfBirth(request.getDateOfBirth());
        patient.setMedicalCondition(request.getMedicalCondition());
        patient.setEmergencyContactAvailable(
                request.getEmergencyContactAvailable()
        );

        Patient savedPatient = patientRepository.save(patient);

        return mapToResponse(savedPatient);
    }

    // ==========================================
    // UPDATE PATIENT PROFILE
    // ==========================================

    @Override
    public PatientResponse updateProfile(
            UUID userId,
            PatientRequest request) {

        User user = userRepository.findById(userId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "User not found"
                        )
                );

        if (user.getRole() != Role.PATIENT) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only patients can update patient profiles"
            );
        }

        Patient patient = patientRepository.findByUser(user)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Patient profile not found"
                        )
                );

        validatePatientRequest(request);

        patient.setBloodGroup(request.getBloodGroup());
        patient.setGender(request.getGender());
        patient.setDateOfBirth(request.getDateOfBirth());
        patient.setMedicalCondition(request.getMedicalCondition());
        patient.setEmergencyContactAvailable(
                request.getEmergencyContactAvailable()
        );

        Patient updatedPatient = patientRepository.save(patient);

        return mapToResponse(updatedPatient);
    }

    // ==========================================
    // VALIDATION
    // ==========================================

    private void validatePatientRequest(PatientRequest request) {

        if (request == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Patient details are required"
            );
        }

        if (request.getBloodGroup() == null ||
                request.getGender() == null ||
                request.getDateOfBirth() == null ||
                request.getMedicalCondition() == null ||
                request.getMedicalCondition().isBlank() ||
                request.getEmergencyContactAvailable() == null) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "All patient profile fields are required"
            );
        }

        if (request.getDateOfBirth().isAfter(LocalDate.now())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Date of birth cannot be in the future"
            );
        }
    }

    // ==========================================
    // ENTITY TO RESPONSE MAPPING
    // ==========================================

    private PatientResponse mapToResponse(Patient patient) {

        return new PatientResponse(
                patient.getId(),
                patient.getUser().getName(),
                patient.getBloodGroup(),
                patient.getMedicalCondition()
        );
    }
}
