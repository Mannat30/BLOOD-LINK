
package com.bloodlink.bloodlink_backend.service;

import com.bloodlink.bloodlink_backend.Enum.Role;
import com.bloodlink.bloodlink_backend.dto.HospitalRequest;
import com.bloodlink.bloodlink_backend.dto.HospitalResponse;
import com.bloodlink.bloodlink_backend.entity.Hospital;
import com.bloodlink.bloodlink_backend.entity.User;
import com.bloodlink.bloodlink_backend.repo.HospitalRepository;
import com.bloodlink.bloodlink_backend.repo.Userrepo;

import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class HospitalServiceImp implements HospitalService {

    private final HospitalRepository hospitalRepository;
    private final Userrepo userRepository;

    public HospitalServiceImp(
            HospitalRepository hospitalRepository,
            Userrepo userRepository) {

        this.hospitalRepository = hospitalRepository;
        this.userRepository = userRepository;
    }

    // CREATE HOSPITAL PROFILE
    @Override
    public HospitalResponse createProfile(
            UUID userId,
            HospitalRequest request) {

        User user = userRepository.findById(userId)
                .orElseThrow(() ->
                        new RuntimeException("User not found"));

        if (user.getRole() != Role.HOSPITAL) {
            throw new RuntimeException(
                    "Only hospitals can create profile");
        }

        if (hospitalRepository.existsByUser(user)) {
            throw new RuntimeException(
                    "Hospital profile already exists");
        }

        if (hospitalRepository.existsByRegistrationNumber(
                request.getRegistrationNumber())) {

            throw new RuntimeException(
                    "Registration number already exists");
        }

        Hospital hospital = new Hospital();

        hospital.setUser(user);
        hospital.setHospitalName(request.getHospitalName());
        hospital.setRegistrationNumber(
                request.getRegistrationNumber());
        hospital.setContactPerson(request.getContactPerson());
        hospital.setContactPhone(request.getContactPhone());
        hospital.setCity(request.getCity());
        hospital.setState(request.getState());
        hospital.setPincode(request.getPincode());
        hospital.setLatitude(request.getLatitude());
        hospital.setLongitude(request.getLongitude());
        hospital.setVerified(false);

        Hospital savedHospital =
                hospitalRepository.save(hospital);

        return mapToResponse(savedHospital);
    }

    // GET LOGGED-IN HOSPITAL PROFILE
    @Override
    public HospitalResponse getProfile(UUID userId) {

        User user = userRepository.findById(userId)
                .orElseThrow(() ->
                        new RuntimeException("User not found"));

        Hospital hospital = hospitalRepository.findByUser(user)
                .orElseThrow(() ->
                        new RuntimeException("Hospital not found"));

        return mapToResponse(hospital);
    }

    // UPDATE HOSPITAL PROFILE
    @Override
    public HospitalResponse updateProfile(
            UUID userId,
            HospitalRequest request) {

        User user = userRepository.findById(userId)
                .orElseThrow(() ->
                        new RuntimeException("User not found"));

        Hospital hospital = hospitalRepository.findByUser(user)
                .orElseThrow(() ->
                        new RuntimeException("Hospital not found"));

        hospital.setHospitalName(request.getHospitalName());
        hospital.setContactPerson(request.getContactPerson());
        hospital.setContactPhone(request.getContactPhone());
        hospital.setCity(request.getCity());
        hospital.setState(request.getState());
        hospital.setPincode(request.getPincode());
        hospital.setLatitude(request.getLatitude());
        hospital.setLongitude(request.getLongitude());

        Hospital updatedHospital =
                hospitalRepository.save(hospital);

        return mapToResponse(updatedHospital);
    }

    // GET ALL HOSPITALS
    @Override
    public List<HospitalResponse> getAllHospitals() {

        return hospitalRepository.findAll()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    // COMMON RESPONSE MAPPER
    private HospitalResponse mapToResponse(Hospital hospital) {

        return new HospitalResponse(
                hospital.getId(),
                hospital.getUser().getId(),
                hospital.getHospitalName(),
                hospital.getCity(),
                hospital.getVerified()
        );
    }
}
