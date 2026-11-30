package com.bloodlink.bloodlink_backend.service;

import com.bloodlink.bloodlink_backend.dto.HospitalRequest;
import com.bloodlink.bloodlink_backend.dto.HospitalResponse;

import java.util.List;
import java.util.UUID;

public interface HospitalService {

    HospitalResponse createProfile(UUID userId,
                                   HospitalRequest request);

    HospitalResponse getProfile(UUID userId);
    List<HospitalResponse> getAllHospitals();

    HospitalResponse updateProfile(UUID userId,
                                   HospitalRequest request);
}