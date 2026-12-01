
package com.bloodlink.bloodlink_backend.service;

import com.bloodlink.bloodlink_backend.Enum.*;
import com.bloodlink.bloodlink_backend.dto.BloodRequestDto;
import com.bloodlink.bloodlink_backend.dto.BloodResponse;
import com.bloodlink.bloodlink_backend.entity.*;
import com.bloodlink.bloodlink_backend.repo.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BloodRequestServiceImplTest {

    @Mock
    private BloodRequestRepository bloodRequestRepository;

    @Mock
    private PatientRepository patientRepository;

    @Mock
    private HospitalRepository hospitalRepository;

    @Mock
    private DonorMatchRepository donorMatchRepository;

    @InjectMocks
    private BloodRequestServiceImpl bloodRequestService;

    private User patientUser;
    private User donorUser;
    private Patient patient;
    private Hospital hospital;
    private BloodRequestDto request;

    private UUID hospitalId;
    private UUID requestId;

    @BeforeEach
    void setUp() {

        hospitalId = UUID.randomUUID();
        requestId = UUID.randomUUID();

        patientUser = new User();
        patientUser.setId(UUID.randomUUID());
        patientUser.setRole(Role.PATIENT);

        donorUser = new User();
        donorUser.setId(UUID.randomUUID());
        donorUser.setRole(Role.DONOR);

        patient = new Patient();
        patient.setId(UUID.randomUUID());
        patient.setUser(patientUser);

        hospital = new Hospital();
        hospital.setId(hospitalId);
        hospital.setHospitalName("City Hospital");

        request = new BloodRequestDto();
        request.setPatientName("Test Patient");
        request.setHospitalId(hospitalId);
        request.setBloodGroup(BloodGroup.A_POSITIVE);
        request.setUnitsRequired(2);
        request.setEmergencyType(EmergencyType.ACCIDENT);
        request.setPriority(RequestPriority.HIGH);
        request.setReason("Blood required");
        request.setRequiredBefore(LocalDateTime.now().plusDays(1));
    }

    @Test
    void shouldCreateBloodRequestForPatient() {

        when(hospitalRepository.findById(hospitalId))
                .thenReturn(Optional.of(hospital));

        when(patientRepository.findByUser(patientUser))
                .thenReturn(Optional.of(patient));

        when(bloodRequestRepository.save(any(BloodRequest.class)))
                .thenAnswer(invocation -> {
                    BloodRequest saved = invocation.getArgument(0);
                    saved.setId(requestId);
                    return saved;
                });

        BloodResponse response =
                bloodRequestService.createRequest(request, patientUser);

        assertNotNull(response);
        assertEquals(requestId, response.getRequestId());
        assertEquals(RequestStatus.PENDING, response.getStatus());

        verify(patientRepository).findByUser(patientUser);
        verify(bloodRequestRepository).save(any(BloodRequest.class));
    }

    @Test
    void shouldCreateRequestWhenPatientProfileDoesNotExist() {

        when(hospitalRepository.findById(hospitalId))
                .thenReturn(Optional.of(hospital));

        when(patientRepository.findByUser(patientUser))
                .thenReturn(Optional.empty());

        when(bloodRequestRepository.save(any(BloodRequest.class)))
                .thenAnswer(invocation -> {
                    BloodRequest saved = invocation.getArgument(0);
                    saved.setId(requestId);
                    return saved;
                });

        BloodResponse response =
                bloodRequestService.createRequest(request, patientUser);

        assertNotNull(response);
        assertEquals(requestId, response.getRequestId());

        verify(bloodRequestRepository).save(any(BloodRequest.class));
    }

    @Test
    void shouldCreateRequestForDonor() {

        when(hospitalRepository.findById(hospitalId))
                .thenReturn(Optional.of(hospital));

        when(bloodRequestRepository.save(any(BloodRequest.class)))
                .thenAnswer(invocation -> {
                    BloodRequest saved = invocation.getArgument(0);
                    saved.setId(requestId);
                    return saved;
                });

        BloodResponse response =
                bloodRequestService.createRequest(request, donorUser);

        assertNotNull(response);
        assertEquals(RequestStatus.PENDING, response.getStatus());

        verify(patientRepository, never()).findByUser(any(User.class));
    }

    @Test
    void shouldRejectNullRequester() {

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> bloodRequestService.createRequest(request, null)
        );

        assertEquals(401, exception.getStatusCode().value());
        verify(bloodRequestRepository, never()).save(any());
    }

    @Test
    void shouldRejectUnauthorizedRole() {

        User admin = new User();
        admin.setRole(Role.ADMIN);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> bloodRequestService.createRequest(request, admin)
        );

        assertEquals(403, exception.getStatusCode().value());
        verify(bloodRequestRepository, never()).save(any());
    }

    @Test
    void shouldRejectMissingPatientName() {

        request.setPatientName(" ");

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> bloodRequestService.createRequest(request, patientUser)
        );

        assertEquals(400, exception.getStatusCode().value());
    }

    @Test
    void shouldRejectPatientNameLongerThan100Characters() {

        request.setPatientName("A".repeat(101));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> bloodRequestService.createRequest(request, patientUser)
        );

        assertEquals(400, exception.getStatusCode().value());
    }

    @Test
    void shouldRejectWhenHospitalDoesNotExist() {

        when(hospitalRepository.findById(hospitalId))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> bloodRequestService.createRequest(request, patientUser)
        );

        assertEquals(404, exception.getStatusCode().value());
    }

    @Test
    void shouldRejectInvalidUnits() {

        when(hospitalRepository.findById(hospitalId))
                .thenReturn(Optional.of(hospital));

        request.setUnitsRequired(0);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> bloodRequestService.createRequest(request, patientUser)
        );

        assertEquals(400, exception.getStatusCode().value());
    }

    @Test
    void shouldRejectMoreThanTenUnits() {

        when(hospitalRepository.findById(hospitalId))
                .thenReturn(Optional.of(hospital));

        request.setUnitsRequired(11);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> bloodRequestService.createRequest(request, patientUser)
        );

        assertEquals(400, exception.getStatusCode().value());
    }

    @Test
    void shouldRejectPastRequiredTime() {

        when(hospitalRepository.findById(hospitalId))
                .thenReturn(Optional.of(hospital));

        request.setRequiredBefore(LocalDateTime.now().minusHours(1));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> bloodRequestService.createRequest(request, patientUser)
        );

        assertEquals(400, exception.getStatusCode().value());
    }

    @Test
    void shouldGetOwnBloodRequest() {

        BloodRequest bloodRequest = new BloodRequest();
        bloodRequest.setId(requestId);
        bloodRequest.setRequester(patientUser);
        bloodRequest.setStatus(RequestStatus.PENDING);

        when(bloodRequestRepository.findById(requestId))
                .thenReturn(Optional.of(bloodRequest));

        BloodResponse response =
                bloodRequestService.getRequest(requestId, patientUser);

        assertNotNull(response);
        assertEquals(requestId, response.getRequestId());
        assertEquals(RequestStatus.PENDING, response.getStatus());
    }

    @Test
    void shouldRejectViewingAnotherPatientsRequest() {

        User anotherPatient = new User();
        anotherPatient.setId(UUID.randomUUID());
        anotherPatient.setRole(Role.PATIENT);

        BloodRequest bloodRequest = new BloodRequest();
        bloodRequest.setId(requestId);
        bloodRequest.setRequester(anotherPatient);

        when(bloodRequestRepository.findById(requestId))
                .thenReturn(Optional.of(bloodRequest));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> bloodRequestService.getRequest(requestId, patientUser)
        );

        assertEquals(403, exception.getStatusCode().value());
    }

    @Test
    void shouldRejectUnmatchedDonorViewingRequest() {

        BloodRequest bloodRequest = new BloodRequest();
        bloodRequest.setId(requestId);
        bloodRequest.setRequester(patientUser);

        when(bloodRequestRepository.findById(requestId))
                .thenReturn(Optional.of(bloodRequest));

        when(donorMatchRepository.existsByDonor_User_IdAndBloodRequest_Id(
                donorUser.getId(), requestId))
                .thenReturn(false);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> bloodRequestService.getRequest(requestId, donorUser)
        );

        assertEquals(403, exception.getStatusCode().value());
    }

    @Test
    void shouldRejectWhenRequestDoesNotExist() {

        when(bloodRequestRepository.findById(requestId))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> bloodRequestService.getRequest(requestId, patientUser)
        );

        assertEquals(404, exception.getStatusCode().value());
    }

    @Test
    void shouldGetPendingRequestsForPatient() {

        BloodRequest bloodRequest = new BloodRequest();
        bloodRequest.setId(requestId);
        bloodRequest.setStatus(RequestStatus.PENDING);

        when(bloodRequestRepository.findByRequester_IdAndStatus(
                patientUser.getId(), RequestStatus.PENDING))
                .thenReturn(List.of(bloodRequest));

        List<BloodResponse> responses =
                bloodRequestService.getPendingRequests(patientUser);

        assertEquals(1, responses.size());
        assertEquals(RequestStatus.PENDING, responses.get(0).getStatus());
    }

    @Test
    void shouldGetOnlyMatchedPendingRequestsForDonor() {

        BloodRequest bloodRequest = new BloodRequest();
        bloodRequest.setId(requestId);
        bloodRequest.setStatus(RequestStatus.PENDING);

        when(bloodRequestRepository.findAll())
                .thenReturn(List.of(bloodRequest));

        when(donorMatchRepository.existsByDonor_User_IdAndBloodRequest_Id(
                donorUser.getId(), requestId))
                .thenReturn(true);

        List<BloodResponse> responses =
                bloodRequestService.getPendingRequests(donorUser);

        assertEquals(1, responses.size());
        assertEquals(requestId, responses.get(0).getRequestId());
    }

    @Test
    void shouldReturnEmptyPendingRequests() {

        when(bloodRequestRepository.findByRequester_IdAndStatus(
                patientUser.getId(), RequestStatus.PENDING))
                .thenReturn(List.of());

        List<BloodResponse> responses =
                bloodRequestService.getPendingRequests(patientUser);

        assertTrue(responses.isEmpty());
    }

    @Test
    void shouldCancelOwnPendingRequest() {

        BloodRequest bloodRequest = new BloodRequest();
        bloodRequest.setId(requestId);
        bloodRequest.setRequester(patientUser);
        bloodRequest.setStatus(RequestStatus.PENDING);

        when(bloodRequestRepository.findByIdAndRequester_Id(
                requestId, patientUser.getId()))
                .thenReturn(Optional.of(bloodRequest));

        when(bloodRequestRepository.save(any(BloodRequest.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        BloodResponse response =
                bloodRequestService.cancelRequest(requestId, patientUser);

        assertEquals(RequestStatus.CANCELLED, response.getStatus());
        verify(bloodRequestRepository).save(bloodRequest);
    }

    @Test
    void shouldRejectDonorCancellingRequest() {

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> bloodRequestService.cancelRequest(requestId, donorUser)
        );

        assertEquals(403, exception.getStatusCode().value());
    }

    @Test
    void shouldRejectCancellingAnotherPatientsRequest() {

        when(bloodRequestRepository.findByIdAndRequester_Id(
                requestId, patientUser.getId()))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> bloodRequestService.cancelRequest(requestId, patientUser)
        );

        assertEquals(404, exception.getStatusCode().value());
    }

    @Test
    void shouldRejectCancellingNonPendingRequest() {

        BloodRequest bloodRequest = new BloodRequest();
        bloodRequest.setId(requestId);
        bloodRequest.setStatus(RequestStatus.CANCELLED);

        when(bloodRequestRepository.findByIdAndRequester_Id(
                requestId, patientUser.getId()))
                .thenReturn(Optional.of(bloodRequest));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> bloodRequestService.cancelRequest(requestId, patientUser)
        );

        assertEquals(409, exception.getStatusCode().value());
    }
}
