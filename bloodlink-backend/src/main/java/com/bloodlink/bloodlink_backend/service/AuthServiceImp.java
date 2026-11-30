
package com.bloodlink.bloodlink_backend.service;

import com.bloodlink.bloodlink_backend.Enum.Userstatus;
import com.bloodlink.bloodlink_backend.Enum.Role;

import com.bloodlink.bloodlink_backend.dto.AuthResponse;
import com.bloodlink.bloodlink_backend.dto.LoginRequest;
import com.bloodlink.bloodlink_backend.dto.RegisterRequest;

import com.bloodlink.bloodlink_backend.entity.User;
import com.bloodlink.bloodlink_backend.entity.Patient;

import com.bloodlink.bloodlink_backend.repo.Userrepo;
import com.bloodlink.bloodlink_backend.repo.PatientRepository;

import com.bloodlink.bloodlink_backend.security.JwtService;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;

@Service
@RequiredArgsConstructor
public class AuthServiceImp implements AuthService {

    private final Userrepo repo;
    private final PatientRepository patientRepository;

    private final PasswordEncoder encode;
    private final AuthenticationManager manager;
    private final JwtService jwtService;

    // =========================
    // REGISTER
    // =========================

    @Override
    @Transactional
    public AuthResponse register(RegisterRequest req) {

        // Check duplicate email
        if (repo.existsByEmail(req.getEmail())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Email already exists"
            );
        }

        // Check duplicate phone
        if (repo.existsByPhoneNumber(req.getPhoneNumber())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Phone number already exists"
            );
        }

        // Validate role
        if (req.getRole() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Role is required"
            );
        }

        // Create User
        User user = new User();

        user.setName(req.getName());
        user.setEmail(req.getEmail());
        user.setPhoneNumber(req.getPhoneNumber());

        user.setPassword(
                encode.encode(req.getPassword())
        );

        user.setRole(req.getRole());
        user.setStatus(Userstatus.ACTIVE);

        // Save User
        user = repo.save(user);

        // =========================
        // CREATE PATIENT PROFILE
        // =========================

        if (req.getRole() == Role.PATIENT) {

            // Validate patient-specific fields
            if (
                    req.getBloodGroup() == null ||
                            req.getGender() == null ||
                            req.getDateOfBirth() == null ||
                            req.getMedicalCondition() == null ||
                            req.getMedicalCondition().isBlank() ||
                            req.getEmergencyContactAvailable() == null
            ) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "All patient profile fields are required"
                );
            }

            if (req.getDateOfBirth().isAfter(
                    java.time.LocalDate.now()
            )) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Date of birth cannot be in the future"
                );
            }

            Patient patient = new Patient();

            patient.setUser(user);
            patient.setBloodGroup(req.getBloodGroup());
            patient.setGender(req.getGender());
            patient.setDateOfBirth(req.getDateOfBirth());
            patient.setMedicalCondition(req.getMedicalCondition());
            patient.setEmergencyContactAvailable(
                    req.getEmergencyContactAvailable()
            );

            patientRepository.save(patient);
        }

        // Return response
        return new AuthResponse(
                null,
                "User registered successfully",
                user.getRole().name(),
                user.getId()
        );
    }

    // =========================
    // LOGIN
    // =========================

    @Override
    public AuthResponse login(LoginRequest req) {

        // Authenticate user
        manager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        req.getEmail(),
                        req.getPassword()
                )
        );

        // Find user
        User user = repo.findByEmail(req.getEmail())
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "User not found"
                        )
                );

        // Generate JWT
        String token = jwtService.generateToken(user);

        // Return response
        return new AuthResponse(
                token,
                "User logged in successfully",
                user.getRole().name(),
                user.getId()
        );
    }
}
