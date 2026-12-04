
package com.bloodlink.bloodlink_backend.service;

import com.bloodlink.bloodlink_backend.Enum.AllocationStatus;
import com.bloodlink.bloodlink_backend.Enum.Role;
import com.bloodlink.bloodlink_backend.Enum.Userstatus;
import com.bloodlink.bloodlink_backend.dto.BloodAllocationRequest;
import com.bloodlink.bloodlink_backend.dto.BloodAllocationResponse;
import com.bloodlink.bloodlink_backend.entity.BloodAllocation;
import com.bloodlink.bloodlink_backend.entity.BloodRequest;
import com.bloodlink.bloodlink_backend.entity.DonationHistory;
import com.bloodlink.bloodlink_backend.entity.Donor;
import com.bloodlink.bloodlink_backend.entity.Hospital;
import com.bloodlink.bloodlink_backend.entity.User;
import com.bloodlink.bloodlink_backend.repo.BloodAllocationRepository;
import com.bloodlink.bloodlink_backend.repo.DonationHistoryRepository;
import com.bloodlink.bloodlink_backend.repo.HospitalRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BloodAllocationServiceImplTest {

    @Mock
    private BloodAllocationRepository bloodAllocationRepository;

    @Mock
    private DonationHistoryRepository donationHistoryRepository;

    @Mock
    private HospitalRepository hospitalRepository;

    @InjectMocks
    private BloodAllocationServiceImpl bloodAllocationService;

    private UUID donationId;
    private UUID allocationId;
    private UUID donorId;
    private UUID requestId;
    private UUID hospitalId;
    private UUID userId;

    private User hospitalUser;
    private User donorUser;

    private Donor donor;
    private Hospital hospital;
    private BloodRequest bloodRequest;
    private DonationHistory donation;
    private BloodAllocationRequest request;

    @BeforeEach
    void setUp() {

        donationId = UUID.randomUUID();
        allocationId = UUID.randomUUID();
        donorId = UUID.randomUUID();
        requestId = UUID.randomUUID();
        hospitalId = UUID.randomUUID();
        userId = UUID.randomUUID();

        // Hospital user
        hospitalUser = new User();
        hospitalUser.setId(userId);
        hospitalUser.setName("Test Hospital");
        hospitalUser.setEmail("hospital@test.com");
        hospitalUser.setRole(Role.HOSPITAL);
        hospitalUser.setStatus(Userstatus.ACTIVE);

        // Donor user
        donorUser = new User();
        donorUser.setId(UUID.randomUUID());
        donorUser.setName("Test Donor");
        donorUser.setEmail("donor@test.com");
        donorUser.setRole(Role.DONOR);
        donorUser.setStatus(Userstatus.ACTIVE);

        // Donor
        donor = new Donor();
        donor.setId(donorId);
        donor.setUser(donorUser);

        // Hospital
        hospital = new Hospital();
        hospital.setId(hospitalId);
        hospital.setUser(hospitalUser);

        // Blood request
        bloodRequest = new BloodRequest();
        bloodRequest.setId(requestId);
        bloodRequest.setHospital(hospital);

        // Successful donation
        donation = new DonationHistory();
        donation.setId(donationId);
        donation.setDonor(donor);
        donation.setBloodRequest(bloodRequest);
        donation.setSuccessful(true);
        donation.setUnitsDonated(2);

        // Allocation request
        request = new BloodAllocationRequest();
        request.setAllocatedUnits(2);
    }

    // =========================================
    // TEST 1: SUCCESSFUL ALLOCATION
    // =========================================

    @Test
    void shouldAllocateBlood() {

        when(hospitalRepository.findByUser(hospitalUser))
                .thenReturn(Optional.of(hospital));

        when(donationHistoryRepository.findById(donationId))
                .thenReturn(Optional.of(donation));

        when(bloodAllocationRepository
                .existsByBloodRequestIdAndDonorId(requestId, donorId))
                .thenReturn(false);

        when(bloodAllocationRepository.save(any(BloodAllocation.class)))
                .thenAnswer(invocation -> {
                    BloodAllocation allocation = invocation.getArgument(0);
                    allocation.setId(allocationId);
                    allocation.setAllocatedAt(LocalDateTime.now());
                    return allocation;
                });

        BloodAllocationResponse response =
                bloodAllocationService.allocateBlood(
                        donationId,
                        request,
                        hospitalUser
                );

        assertNotNull(response);

        assertEquals(allocationId, response.getAllocationId());
        assertEquals(donorId, response.getDonorId());
        assertEquals(requestId, response.getBloodRequestId());
        assertEquals(hospitalId, response.getHospitalId());
        assertEquals(2, response.getAllocatedUnits());
        assertEquals(AllocationStatus.ALLOCATED, response.getStatus());
        assertNotNull(response.getAllocatedAt());

        verify(hospitalRepository).findByUser(hospitalUser);
        verify(donationHistoryRepository).findById(donationId);
        verify(bloodAllocationRepository).save(any(BloodAllocation.class));
    }

    // =========================================
    // TEST 2: NULL USER
    // =========================================

    @Test
    void shouldRejectNullUser() {

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> bloodAllocationService.allocateBlood(
                        donationId,
                        request,
                        null
                )
        );

        assertEquals(HttpStatus.UNAUTHORIZED, exception.getStatusCode());

        verifyNoInteractions(
                hospitalRepository,
                donationHistoryRepository,
                bloodAllocationRepository
        );
    }

    // =========================================
    // TEST 3: WRONG USER ROLE
    // =========================================

    @Test
    void shouldRejectNonHospitalUser() {

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> bloodAllocationService.allocateBlood(
                        donationId,
                        request,
                        donorUser
                )
        );

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());

        verifyNoInteractions(
                hospitalRepository,
                donationHistoryRepository,
                bloodAllocationRepository
        );
    }

    // =========================================
    // TEST 4: NULL ALLOCATION REQUEST
    // =========================================

    @Test
    void shouldRejectNullRequest() {

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> bloodAllocationService.allocateBlood(
                        donationId,
                        null,
                        hospitalUser
                )
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());

        verifyNoInteractions(
                hospitalRepository,
                donationHistoryRepository,
                bloodAllocationRepository
        );
    }

    // =========================================
    // TEST 5: NULL ALLOCATED UNITS
    // =========================================

    @Test
    void shouldRejectNullAllocatedUnits() {

        request.setAllocatedUnits(null);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> bloodAllocationService.allocateBlood(
                        donationId,
                        request,
                        hospitalUser
                )
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());

        verifyNoInteractions(
                hospitalRepository,
                donationHistoryRepository,
                bloodAllocationRepository
        );
    }

    // =========================================
    // TEST 6: ZERO ALLOCATED UNITS
    // =========================================

    @Test
    void shouldRejectZeroAllocatedUnits() {

        request.setAllocatedUnits(0);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> bloodAllocationService.allocateBlood(
                        donationId,
                        request,
                        hospitalUser
                )
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());

        verifyNoInteractions(
                hospitalRepository,
                donationHistoryRepository,
                bloodAllocationRepository
        );
    }

    // =========================================
    // TEST 7: NEGATIVE ALLOCATED UNITS
    // =========================================

    @Test
    void shouldRejectNegativeAllocatedUnits() {

        request.setAllocatedUnits(-2);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> bloodAllocationService.allocateBlood(
                        donationId,
                        request,
                        hospitalUser
                )
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());

        verifyNoInteractions(
                hospitalRepository,
                donationHistoryRepository,
                bloodAllocationRepository
        );
    }

    // =========================================
    // TEST 8: HOSPITAL PROFILE NOT FOUND
    // =========================================

    @Test
    void shouldRejectWhenHospitalProfileDoesNotExist() {

        when(hospitalRepository.findByUser(hospitalUser))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> bloodAllocationService.allocateBlood(
                        donationId,
                        request,
                        hospitalUser
                )
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());

        verify(hospitalRepository).findByUser(hospitalUser);

        verifyNoInteractions(
                donationHistoryRepository,
                bloodAllocationRepository
        );
    }

    // =========================================
    // TEST 9: DONATION NOT FOUND
    // =========================================

    @Test
    void shouldRejectWhenDonationDoesNotExist() {

        when(hospitalRepository.findByUser(hospitalUser))
                .thenReturn(Optional.of(hospital));

        when(donationHistoryRepository.findById(donationId))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> bloodAllocationService.allocateBlood(
                        donationId,
                        request,
                        hospitalUser
                )
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());

        verify(bloodAllocationRepository, never())
                .save(any(BloodAllocation.class));
    }

    // =========================================
    // TEST 10: UNSUCCESSFUL DONATION
    // =========================================

    @Test
    void shouldRejectUnsuccessfulDonation() {

        donation.setSuccessful(false);

        when(hospitalRepository.findByUser(hospitalUser))
                .thenReturn(Optional.of(hospital));

        when(donationHistoryRepository.findById(donationId))
                .thenReturn(Optional.of(donation));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> bloodAllocationService.allocateBlood(
                        donationId,
                        request,
                        hospitalUser
                )
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());

        verify(bloodAllocationRepository, never())
                .save(any(BloodAllocation.class));
    }

    // =========================================
    // TEST 11: OTHER HOSPITAL'S REQUEST
    // =========================================

    @Test
    void shouldRejectRequestBelongingToAnotherHospital() {

        Hospital anotherHospital = new Hospital();
        anotherHospital.setId(UUID.randomUUID());

        bloodRequest.setHospital(anotherHospital);

        when(hospitalRepository.findByUser(hospitalUser))
                .thenReturn(Optional.of(hospital));

        when(donationHistoryRepository.findById(donationId))
                .thenReturn(Optional.of(donation));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> bloodAllocationService.allocateBlood(
                        donationId,
                        request,
                        hospitalUser
                )
        );

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());

        verify(bloodAllocationRepository, never())
                .save(any(BloodAllocation.class));
    }

    // =========================================
    // TEST 12: PARTIAL DONATION ALLOCATION
    // =========================================

    @Test
    void shouldRejectPartialDonationAllocation() {

        request.setAllocatedUnits(1);

        when(hospitalRepository.findByUser(hospitalUser))
                .thenReturn(Optional.of(hospital));

        when(donationHistoryRepository.findById(donationId))
                .thenReturn(Optional.of(donation));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> bloodAllocationService.allocateBlood(
                        donationId,
                        request,
                        hospitalUser
                )
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());

        verify(bloodAllocationRepository, never())
                .save(any(BloodAllocation.class));
    }

    // =========================================
    // TEST 13: MORE THAN DONATED UNITS
    // =========================================

    @Test
    void shouldRejectMoreThanDonatedUnits() {

        request.setAllocatedUnits(3);

        when(hospitalRepository.findByUser(hospitalUser))
                .thenReturn(Optional.of(hospital));

        when(donationHistoryRepository.findById(donationId))
                .thenReturn(Optional.of(donation));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> bloodAllocationService.allocateBlood(
                        donationId,
                        request,
                        hospitalUser
                )
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());

        verify(bloodAllocationRepository, never())
                .save(any(BloodAllocation.class));
    }

    // =========================================
    // TEST 14: DUPLICATE ALLOCATION
    // =========================================

    @Test
    void shouldRejectDuplicateAllocation() {

        when(hospitalRepository.findByUser(hospitalUser))
                .thenReturn(Optional.of(hospital));

        when(donationHistoryRepository.findById(donationId))
                .thenReturn(Optional.of(donation));

        when(bloodAllocationRepository
                .existsByBloodRequestIdAndDonorId(requestId, donorId))
                .thenReturn(true);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> bloodAllocationService.allocateBlood(
                        donationId,
                        request,
                        hospitalUser
                )
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());

        verify(bloodAllocationRepository, never())
                .save(any(BloodAllocation.class));
    }

    // =========================================
    // TEST 15: GET ALL ALLOCATIONS
    // =========================================

    @Test
    void shouldGetAllAllocations() {

        BloodAllocation allocation1 = createAllocation(2);
        BloodAllocation allocation2 = createAllocation(3);

        when(bloodAllocationRepository
                .findByHospital_User_IdOrderByAllocatedAtDesc(userId))
                .thenReturn(List.of(allocation1, allocation2));

        List<BloodAllocationResponse> result =
                bloodAllocationService.getAllAllocations(hospitalUser);

        assertNotNull(result);
        assertEquals(2, result.size());
        assertEquals(2, result.get(0).getAllocatedUnits());
        assertEquals(3, result.get(1).getAllocatedUnits());

        verify(bloodAllocationRepository)
                .findByHospital_User_IdOrderByAllocatedAtDesc(userId);
    }

    // =========================================
    // TEST 16: EMPTY ALLOCATION LIST
    // =========================================

    @Test
    void shouldReturnEmptyAllocationList() {

        when(bloodAllocationRepository
                .findByHospital_User_IdOrderByAllocatedAtDesc(userId))
                .thenReturn(List.of());

        List<BloodAllocationResponse> result =
                bloodAllocationService.getAllAllocations(hospitalUser);

        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    // =========================================
    // TEST 17: GET ONE ALLOCATION
    // =========================================

    @Test
    void shouldGetOneAllocation() {

        BloodAllocation allocation = createAllocation(2);
        allocation.setId(allocationId);

        when(bloodAllocationRepository
                .findByIdAndHospital_User_Id(allocationId, userId))
                .thenReturn(Optional.of(allocation));

        BloodAllocationResponse response =
                bloodAllocationService.getAllocation(
                        allocationId,
                        hospitalUser
                );

        assertNotNull(response);
        assertEquals(allocationId, response.getAllocationId());
        assertEquals(donorId, response.getDonorId());
        assertEquals(requestId, response.getBloodRequestId());
        assertEquals(hospitalId, response.getHospitalId());
        assertEquals(2, response.getAllocatedUnits());
        assertEquals(AllocationStatus.ALLOCATED, response.getStatus());
    }

    // =========================================
    // TEST 18: ALLOCATION NOT FOUND
    // =========================================

    @Test
    void shouldRejectWhenAllocationDoesNotExist() {

        when(bloodAllocationRepository
                .findByIdAndHospital_User_Id(allocationId, userId))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> bloodAllocationService.getAllocation(
                        allocationId,
                        hospitalUser
                )
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }

    // =========================================
    // TEST 19: GET ALL WITH WRONG ROLE
    // =========================================

    @Test
    void shouldRejectGettingAllocationsForNonHospitalUser() {

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> bloodAllocationService.getAllAllocations(donorUser)
        );

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());

        verifyNoInteractions(bloodAllocationRepository);
    }

    // =========================================
    // TEST 20: GET ONE WITH WRONG ROLE
    // =========================================

    @Test
    void shouldRejectGettingAllocationForNonHospitalUser() {

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> bloodAllocationService.getAllocation(
                        allocationId,
                        donorUser
                )
        );

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());

        verifyNoInteractions(bloodAllocationRepository);
    }

    // =========================================
    // HELPER METHOD
    // =========================================

    private BloodAllocation createAllocation(int units) {

        BloodAllocation allocation = new BloodAllocation();

        allocation.setId(UUID.randomUUID());
        allocation.setDonor(donor);
        allocation.setBloodRequest(bloodRequest);
        allocation.setHospital(hospital);
        allocation.setAllocatedUnits(units);
        allocation.setStatus(AllocationStatus.ALLOCATED);
        allocation.setAllocatedAt(LocalDateTime.now());

        return allocation;
    }
}
