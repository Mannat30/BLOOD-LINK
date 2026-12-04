
package com.bloodlink.bloodlink_backend.service;

import com.bloodlink.bloodlink_backend.Enum.BloodGroup;
import com.bloodlink.bloodlink_backend.Enum.DonorMatchStatus;
import com.bloodlink.bloodlink_backend.Enum.NotificationStatus;
import com.bloodlink.bloodlink_backend.Enum.RequestPriority;
import com.bloodlink.bloodlink_backend.Enum.RequestStatus;
import com.bloodlink.bloodlink_backend.Enum.Role;
import com.bloodlink.bloodlink_backend.entity.BloodRequest;
import com.bloodlink.bloodlink_backend.entity.Donor;
import com.bloodlink.bloodlink_backend.entity.DonorMatch;
import com.bloodlink.bloodlink_backend.entity.Hospital;
import com.bloodlink.bloodlink_backend.entity.Notification;
import com.bloodlink.bloodlink_backend.entity.User;
import com.bloodlink.bloodlink_backend.repo.DonorMatchRepository;
import com.bloodlink.bloodlink_backend.repo.NotificationRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationServiceImplTest {

    @Mock
    private NotificationRepository notificationRepository;

    @Mock
    private DonorMatchRepository donorMatchRepository;

    @InjectMocks
    private NotificationServiceImpl notificationService;

    private DonorMatch donorMatch;
    private BloodRequest bloodRequest;
    private Hospital hospital;
    private Notification notification;

    private User donorUser;
    private UUID donorUserId;
    private UUID notificationId;

    @BeforeEach
    void setUp() {

        notificationId = UUID.randomUUID();
        donorUserId = UUID.randomUUID();

        // Authenticated donor / request creator
        donorUser = mock(User.class);

        lenient().when(donorUser.getId()).thenReturn(donorUserId);
        lenient().when(donorUser.getRole()).thenReturn(Role.DONOR);

        // Hospital
        hospital = new Hospital();
        hospital.setHospitalName("City Hospital");

        // Blood request
        bloodRequest = new BloodRequest();

        bloodRequest.setBloodGroup(BloodGroup.A_POSITIVE);
        bloodRequest.setHospital(hospital);
        bloodRequest.setUnitsRequired(2);
        bloodRequest.setPriority(RequestPriority.HIGH);

        // Important: authenticated user is the request creator
        bloodRequest.setRequester(donorUser);
        bloodRequest.setStatus(RequestStatus.PENDING);

        // Donor
        Donor donor = mock(Donor.class);
        lenient().when(donor.getUser()).thenReturn(donorUser);

        // Donor match
        donorMatch = new DonorMatch();

        donorMatch.setBloodRequest(bloodRequest);
        donorMatch.setDonor(donor);
        donorMatch.setNotificationSent(false);
        donorMatch.setAccepted(false);
        donorMatch.setApplicationStatus(DonorMatchStatus.PENDING);

        // Notification
        notification = new Notification();

        notification.setDonorMatch(donorMatch);
        notification.setTitle("Blood Donation Request");
        notification.setStatus(NotificationStatus.SENT);
    }

    // TEST 1: SEND NOTIFICATION

    @Test
    void shouldSendNotification() {

        when(notificationRepository.save(any(Notification.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        when(donorMatchRepository.save(any(DonorMatch.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Notification result =
                notificationService.sendNotification(donorMatch);

        assertNotNull(result);

        assertEquals("Blood Donation Request", result.getTitle());

        assertEquals(NotificationStatus.SENT, result.getStatus());

        assertNotNull(result.getMessage());

        assertTrue(result.getMessage().contains("A_POSITIVE"));

        assertTrue(result.getMessage().contains("City Hospital"));

        assertTrue(result.getMessage().contains("2"));

        assertTrue(donorMatch.getNotificationSent());

        verify(notificationRepository, times(1))
                .save(any(Notification.class));

        verify(donorMatchRepository, times(1))
                .save(donorMatch);
    }

    // TEST 2: GET ALL NOTIFICATIONS

    @Test
    void shouldGetAllNotifications() {

        Notification notification1 = new Notification();
        Notification notification2 = new Notification();

        when(notificationRepository
                .findByRecipientUser_IdOrderByCreatedAtDesc(donorUserId))
                .thenReturn(List.of(notification1, notification2));

        List<Notification> result =
                notificationService.getAllNotifications(donorUser);

        assertNotNull(result);

        assertEquals(2, result.size());

        verify(notificationRepository, times(1))
                .findByRecipientUser_IdOrderByCreatedAtDesc(donorUserId);
    }

    // TEST 3: GET NOTIFICATION BY ID

    @Test
    void shouldGetNotificationById() {

        when(notificationRepository
                .findByIdAndRecipientUser_Id(notificationId, donorUserId))
                .thenReturn(Optional.of(notification));

        Notification result =
                notificationService.getNotificationById(
                        notificationId,
                        donorUser
                );

        assertNotNull(result);

        assertSame(notification, result);

        verify(notificationRepository, times(1))
                .findByIdAndRecipientUser_Id(notificationId, donorUserId);
    }

    // TEST 4: NOTIFICATION NOT FOUND

    @Test
    void shouldRejectWhenNotificationDoesNotExist() {

        when(notificationRepository
                .findByIdAndRecipientUser_Id(notificationId, donorUserId))
                .thenReturn(Optional.empty());

        ResponseStatusException exception =
                assertThrows(
                        ResponseStatusException.class,
                        () -> notificationService.getNotificationById(
                                notificationId,
                                donorUser
                        )
                );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());

        assertEquals("Notification not found", exception.getReason());
    }

    // TEST 5: MARK AS READ

    @Test
    void shouldMarkNotificationAsRead() {

        notification.setStatus(NotificationStatus.SENT);

        when(notificationRepository
                .findByIdAndRecipientUser_Id(notificationId, donorUserId))
                .thenReturn(Optional.of(notification));

        when(notificationRepository.save(any(Notification.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Notification result =
                notificationService.markAsRead(
                        notificationId,
                        donorUser
                );

        assertNotNull(result);

        assertEquals(NotificationStatus.READ, result.getStatus());

        assertNotNull(result.getReadAt());

        verify(notificationRepository, times(1))
                .findByIdAndRecipientUser_Id(notificationId, donorUserId);

        verify(notificationRepository, times(1))
                .save(notification);
    }

    // TEST 6: ACCEPT REQUEST

    @Test
    void shouldAcceptRequest() {

        notification.setStatus(NotificationStatus.SENT);
        donorMatch.setAccepted(false);
        donorMatch.setApplicationStatus(DonorMatchStatus.PENDING);

        when(notificationRepository
                .findByIdAndRecipientUser_Id(notificationId, donorUserId))
                .thenReturn(Optional.of(notification));

        when(donorMatchRepository.save(any(DonorMatch.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        when(notificationRepository.save(any(Notification.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Notification result =
                notificationService.acceptRequest(
                        notificationId,
                        donorUser
                );

        assertNotNull(result);

        assertEquals(NotificationStatus.ACCEPTED, result.getStatus());

        assertTrue(donorMatch.getAccepted());

        assertEquals(
                DonorMatchStatus.ACCEPTED,
                donorMatch.getApplicationStatus()
        );

        assertNotNull(donorMatch.getRespondedAt());

        verify(donorMatchRepository, times(1))
                .save(donorMatch);

        // Saves the updated notification and donor response notification
        verify(notificationRepository, times(2))
                .save(any(Notification.class));
    }

    // TEST 7: ACCEPT REQUEST - NOT FOUND

    @Test
    void shouldRejectAcceptWhenNotificationDoesNotExist() {

        when(notificationRepository
                .findByIdAndRecipientUser_Id(notificationId, donorUserId))
                .thenReturn(Optional.empty());

        ResponseStatusException exception =
                assertThrows(
                        ResponseStatusException.class,
                        () -> notificationService.acceptRequest(
                                notificationId,
                                donorUser
                        )
                );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());

        assertEquals("Notification not found", exception.getReason());

        verify(donorMatchRepository, never())
                .save(any(DonorMatch.class));

        verify(notificationRepository, never())
                .save(any(Notification.class));
    }

    // TEST 8: REJECT REQUEST

    @Test
    void shouldRejectRequest() {

        notification.setStatus(NotificationStatus.SENT);
        donorMatch.setAccepted(false);
        donorMatch.setApplicationStatus(DonorMatchStatus.PENDING);

        when(notificationRepository
                .findByIdAndRecipientUser_Id(notificationId, donorUserId))
                .thenReturn(Optional.of(notification));

        when(donorMatchRepository.save(any(DonorMatch.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        when(notificationRepository.save(any(Notification.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Notification result =
                notificationService.rejectRequest(
                        notificationId,
                        donorUser
                );

        assertNotNull(result);

        assertEquals(NotificationStatus.REJECTED, result.getStatus());

        assertFalse(donorMatch.getAccepted());

        assertEquals(
                DonorMatchStatus.REJECTED,
                donorMatch.getApplicationStatus()
        );

        assertNotNull(donorMatch.getRespondedAt());

        verify(donorMatchRepository, times(1))
                .save(donorMatch);

        // Saves the updated notification and donor response notification
        verify(notificationRepository, times(2))
                .save(any(Notification.class));
    }

    // TEST 9: REJECT REQUEST - NOT FOUND

    @Test
    void shouldRejectRejectWhenNotificationDoesNotExist() {

        when(notificationRepository
                .findByIdAndRecipientUser_Id(notificationId, donorUserId))
                .thenReturn(Optional.empty());

        ResponseStatusException exception =
                assertThrows(
                        ResponseStatusException.class,
                        () -> notificationService.rejectRequest(
                                notificationId,
                                donorUser
                        )
                );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());

        assertEquals("Notification not found", exception.getReason());

        verify(donorMatchRepository, never())
                .save(any(DonorMatch.class));

        verify(notificationRepository, never())
                .save(any(Notification.class));
    }

    // TEST 10: EMPTY NOTIFICATION LIST

    @Test
    void shouldReturnEmptyNotificationList() {

        when(notificationRepository
                .findByRecipientUser_IdOrderByCreatedAtDesc(donorUserId))
                .thenReturn(List.of());

        List<Notification> result =
                notificationService.getAllNotifications(donorUser);

        assertNotNull(result);

        assertTrue(result.isEmpty());

        verify(notificationRepository, times(1))
                .findByRecipientUser_IdOrderByCreatedAtDesc(donorUserId);
    }
}
