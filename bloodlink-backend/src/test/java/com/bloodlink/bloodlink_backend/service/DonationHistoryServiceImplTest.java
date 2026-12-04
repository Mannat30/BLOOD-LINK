
package com.bloodlink.bloodlink_backend.service;

import com.bloodlink.bloodlink_backend.Enum.NotificationStatus;
import com.bloodlink.bloodlink_backend.Enum.RequestStatus;
import com.bloodlink.bloodlink_backend.Enum.Role;
import com.bloodlink.bloodlink_backend.dto.DonationHistoryRequest;
import com.bloodlink.bloodlink_backend.dto.DonationHistoryResponse;
import com.bloodlink.bloodlink_backend.entity.*;
import com.bloodlink.bloodlink_backend.repo.BloodRequestRepository;
import com.bloodlink.bloodlink_backend.repo.DonationHistoryRepository;
import com.bloodlink.bloodlink_backend.repo.DonorRepo;
import com.bloodlink.bloodlink_backend.repo.NotificationRepository;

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
class DonationHistoryServiceImplTest {

    @Mock
    private DonationHistoryRepository donationHistoryRepository;

    @Mock
    private NotificationRepository notificationRepository;

    @Mock
    private DonorRepo donorRepo;

    @Mock
    private BloodRequestRepository bloodRequestRepository;

    @InjectMocks
    private DonationHistoryServiceImpl donationHistoryService;

    private UUID notificationId;
    private UUID donationId;
    private UUID donorId;
    private UUID requestId;
    private UUID userId;

    private User donorUser;
    private Notification notification;
    private DonorMatch donorMatch;
    private Donor donor;
    private BloodRequest bloodRequest;
    private DonationHistoryRequest request;

    @BeforeEach
    void setUp() {

        notificationId = UUID.randomUUID();
        donationId = UUID.randomUUID();
        donorId = UUID.randomUUID();
        requestId = UUID.randomUUID();
        userId = UUID.randomUUID();

        // DONOR USER
        donorUser = new User();
        donorUser.setId(userId);
        donorUser.setRole(Role.DONOR);

        // DONOR PROFILE
        donor = new Donor();
        donor.setId(donorId);
        donor.setUser(donorUser);
        donor.setSuccessfulDonations(0);
        donor.setTotalRequestsAccepted(0);
        donor.setAvailable(true);

        // BLOOD REQUEST
        bloodRequest = new BloodRequest();
        bloodRequest.setId(requestId);
        bloodRequest.setUnitsRequired(10);
        bloodRequest.setRemainingUnits(10);
        bloodRequest.setFulfilledUnits(0);
        bloodRequest.setStatus(RequestStatus.IN_PROGRESS);

        // DONOR MATCH
        donorMatch = new DonorMatch();
        donorMatch.setDonor(donor);
        donorMatch.setBloodRequest(bloodRequest);
        donorMatch.setAccepted(true);

        // NOTIFICATION
        notification = new Notification();
        notification.setId(notificationId);
        notification.setDonorMatch(donorMatch);
        notification.setRecipientUser(donorUser);
        notification.setStatus(NotificationStatus.ACCEPTED);

        // DONATION REQUEST
        request = new DonationHistoryRequest();
        request.setUnitsDonated(2);
    }

    // TEST 1: SUCCESSFUL DONATION

    @Test
    void shouldCreateDonation() {

        when(notificationRepository.findByIdAndRecipientUser_Id(
                notificationId, userId
        )).thenReturn(Optional.of(notification));

        when(bloodRequestRepository.findByIdForUpdate(requestId))
                .thenReturn(Optional.of(bloodRequest));

        when(donorRepo.findByUser(donorUser))
                .thenReturn(Optional.of(donor));

        when(donationHistoryRepository.existsByDonor_IdAndBloodRequest_Id(
                donorId, requestId
        )).thenReturn(false);

        when(donationHistoryRepository.save(any(DonationHistory.class)))
                .thenAnswer(invocation -> {
                    DonationHistory donation = invocation.getArgument(0);
                    donation.setId(donationId);
                    donation.setDonationDate(LocalDateTime.now());
                    return donation;
                });

        DonationHistoryResponse response =
                donationHistoryService.donate(
                        notificationId, request, donorUser
                );

        assertNotNull(response);
        assertEquals(donationId, response.getDonationId());
        assertEquals(donorId, response.getDonorId());
        assertEquals(requestId, response.getRequestId());
        assertEquals(2, response.getUnitsDonated());
        assertTrue(response.getSuccessful());

        assertEquals(8, bloodRequest.getRemainingUnits());
        assertEquals(2, bloodRequest.getFulfilledUnits());
        assertEquals(RequestStatus.IN_PROGRESS, bloodRequest.getStatus());

        assertEquals(1, donor.getSuccessfulDonations());
        assertEquals(1, donor.getTotalRequestsAccepted());
        assertFalse(donor.getAvailable());

        verify(donationHistoryRepository).save(any(DonationHistory.class));
        verify(bloodRequestRepository).save(bloodRequest);
        verify(donorRepo).save(donor);
    }

    // TEST 2: NOTIFICATION NOT FOUND

    @Test
    void shouldRejectWhenNotificationDoesNotExist() {

        when(notificationRepository.findByIdAndRecipientUser_Id(
                notificationId, userId
        )).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> donationHistoryService.donate(
                        notificationId, request, donorUser
                )
        );

        assertEquals(
                "Donation invitation not found",
                exception.getReason()
        );

        verify(donationHistoryRepository, never())
                .save(any(DonationHistory.class));
    }

    // TEST 3: DONOR MATCH NOT FOUND

    @Test
    void shouldRejectWhenDonorMatchDoesNotExist() {

        notification.setDonorMatch(null);

        when(notificationRepository.findByIdAndRecipientUser_Id(
                notificationId, userId
        )).thenReturn(Optional.of(notification));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> donationHistoryService.donate(
                        notificationId, request, donorUser
                )
        );

        assertEquals(
                "This invitation does not belong to the logged-in donor",
                exception.getReason()
        );

        verify(donationHistoryRepository, never())
                .save(any(DonationHistory.class));
    }

    // TEST 4: ZERO UNITS

    @Test
    void shouldRejectZeroUnits() {

        request.setUnitsDonated(0);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> donationHistoryService.donate(
                        notificationId, request, donorUser
                )
        );

        assertEquals(
                "Units donated must be greater than 0",
                exception.getReason()
        );

        verify(notificationRepository, never())
                .findByIdAndRecipientUser_Id(any(), any());

        verify(donationHistoryRepository, never())
                .save(any(DonationHistory.class));
    }

    // TEST 5: NULL UNITS

    @Test
    void shouldRejectNullUnits() {

        request.setUnitsDonated(null);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> donationHistoryService.donate(
                        notificationId, request, donorUser
                )
        );

        assertEquals(
                "Units donated must be greater than 0",
                exception.getReason()
        );

        verify(notificationRepository, never())
                .findByIdAndRecipientUser_Id(any(), any());
    }

    // TEST 6: NEGATIVE UNITS

    @Test
    void shouldRejectNegativeUnits() {

        request.setUnitsDonated(-5);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> donationHistoryService.donate(
                        notificationId, request, donorUser
                )
        );

        assertEquals(
                "Units donated must be greater than 0",
                exception.getReason()
        );

        verify(notificationRepository, never())
                .findByIdAndRecipientUser_Id(any(), any());
    }

    // TEST 7: GET ALL DONATIONS

    @Test
    void shouldGetAllDonations() {

        DonationHistory donation1 = createDonation(2);
        DonationHistory donation2 = createDonation(3);

        when(donationHistoryRepository
                .findByDonor_User_IdOrderByDonationDateDesc(userId))
                .thenReturn(List.of(donation1, donation2));

        List<DonationHistoryResponse> result =
                donationHistoryService.getAllDonations(donorUser);

        assertNotNull(result);
        assertEquals(2, result.size());
        assertEquals(2, result.get(0).getUnitsDonated());
        assertEquals(3, result.get(1).getUnitsDonated());

        verify(donationHistoryRepository)
                .findByDonor_User_IdOrderByDonationDateDesc(userId);
    }

    // TEST 8: EMPTY DONATIONS

    @Test
    void shouldReturnEmptyDonations() {

        when(donationHistoryRepository
                .findByDonor_User_IdOrderByDonationDateDesc(userId))
                .thenReturn(List.of());

        List<DonationHistoryResponse> result =
                donationHistoryService.getAllDonations(donorUser);

        assertNotNull(result);
        assertTrue(result.isEmpty());

        verify(donationHistoryRepository)
                .findByDonor_User_IdOrderByDonationDateDesc(userId);
    }

    // TEST 9: GET ONE DONATION

    @Test
    void shouldGetDonation() {

        DonationHistory donation = createDonation(2);
        donation.setId(donationId);

        when(donationHistoryRepository.findByIdAndDonor_User_Id(
                donationId, userId
        )).thenReturn(Optional.of(donation));

        DonationHistoryResponse response =
                donationHistoryService.getDonation(
                        donationId, donorUser
                );

        assertNotNull(response);
        assertEquals(donationId, response.getDonationId());
        assertEquals(donorId, response.getDonorId());
        assertEquals(requestId, response.getRequestId());
        assertEquals(2, response.getUnitsDonated());
        assertTrue(response.getSuccessful());

        verify(donationHistoryRepository)
                .findByIdAndDonor_User_Id(donationId, userId);
    }

    // TEST 10: DONATION NOT FOUND

    @Test
    void shouldRejectWhenDonationDoesNotExist() {

        when(donationHistoryRepository.findByIdAndDonor_User_Id(
                donationId, userId
        )).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> donationHistoryService.getDonation(
                        donationId, donorUser
                )
        );

        assertEquals(
                "Donation not found",
                exception.getReason()
        );
    }

    // HELPER METHOD

    private DonationHistory createDonation(int units) {

        DonationHistory donation = new DonationHistory();

        donation.setId(UUID.randomUUID());
        donation.setDonor(donor);
        donation.setBloodRequest(bloodRequest);
        donation.setUnitsDonated(units);
        donation.setSuccessful(true);
        donation.setDonationDate(LocalDateTime.now());

        return donation;
    }
}
