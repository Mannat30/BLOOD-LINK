
package com.bloodlink.bloodlink_backend.controller;

import com.bloodlink.bloodlink_backend.entity.DonorMatch;
import com.bloodlink.bloodlink_backend.entity.Notification;
import com.bloodlink.bloodlink_backend.entity.User;
import com.bloodlink.bloodlink_backend.repo.DonorMatchRepository;
import com.bloodlink.bloodlink_backend.service.NotificationService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.core.MethodParameter;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.mockito.Mockito.*;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;


@ExtendWith(MockitoExtension.class)
class NotificationControllerTest {

    @Mock
    private NotificationService notificationService;

    @Mock
    private DonorMatchRepository donorMatchRepository;

    @Mock
    private User requester;

    @InjectMocks
    private NotificationController notificationController;

    private MockMvc mockMvc;

    private UUID donorMatchId;

    private UUID notificationId;


    // =====================================================
    // SETUP
    // =====================================================

    @BeforeEach
    void setUp() {

        donorMatchId = UUID.randomUUID();

        notificationId = UUID.randomUUID();

        HandlerMethodArgumentResolver userResolver =
                new HandlerMethodArgumentResolver() {

                    @Override
                    public boolean supportsParameter(
                            MethodParameter parameter) {

                        return parameter.getParameterType()
                                .equals(User.class);
                    }

                    @Override
                    public Object resolveArgument(
                            MethodParameter parameter,
                            ModelAndViewContainer mavContainer,
                            NativeWebRequest webRequest,
                            WebDataBinderFactory binderFactory) {

                        return requester;
                    }
                };

        mockMvc = MockMvcBuilders
                .standaloneSetup(notificationController)
                .setCustomArgumentResolvers(userResolver)
                .build();
    }


    // =====================================================
    // TEST 1
    // SEND NOTIFICATION
    // =====================================================

    @Test
    void shouldSendNotification() throws Exception {

        DonorMatch donorMatch = mock(DonorMatch.class);

        Notification notification = mock(Notification.class);

        when(donorMatchRepository.findById(donorMatchId))
                .thenReturn(Optional.of(donorMatch));

        when(notificationService.sendNotification(donorMatch))
                .thenReturn(notification);

        mockMvc.perform(
                        post(
                                "/api/notifications/send/{donorMatchId}",
                                donorMatchId
                        )
                )
                .andExpect(status().isOk());

        verify(donorMatchRepository, times(1))
                .findById(donorMatchId);

        verify(notificationService, times(1))
                .sendNotification(donorMatch);
    }


    // =====================================================
    // TEST 2
    // GET ALL NOTIFICATIONS
    // =====================================================

    @Test
    void shouldGetAllNotifications() throws Exception {

        Notification notification1 = mock(Notification.class);

        Notification notification2 = mock(Notification.class);

        when(notificationService.getAllNotifications(requester))
                .thenReturn(List.of(notification1, notification2));

        mockMvc.perform(
                        get("/api/notifications")
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));

        verify(notificationService, times(1))
                .getAllNotifications(requester);
    }


    // =====================================================
    // TEST 3
    // EMPTY NOTIFICATION LIST
    // =====================================================

    @Test
    void shouldReturnEmptyNotificationList() throws Exception {

        when(notificationService.getAllNotifications(requester))
                .thenReturn(List.of());

        mockMvc.perform(
                        get("/api/notifications")
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        verify(notificationService, times(1))
                .getAllNotifications(requester);
    }


    // =====================================================
    // TEST 4
    // GET NOTIFICATION BY ID
    // =====================================================

    @Test
    void shouldGetNotificationById() throws Exception {

        Notification notification = mock(Notification.class);

        when(
                notificationService.getNotificationById(
                        notificationId,
                        requester
                )
        ).thenReturn(notification);

        mockMvc.perform(
                        get(
                                "/api/notifications/{id}",
                                notificationId
                        )
                )
                .andExpect(status().isOk());

        verify(notificationService, times(1))
                .getNotificationById(notificationId, requester);
    }


    // =====================================================
    // TEST 5
    // MARK AS READ
    // =====================================================

    @Test
    void shouldMarkNotificationAsRead() throws Exception {

        Notification notification = mock(Notification.class);

        when(
                notificationService.markAsRead(
                        notificationId,
                        requester
                )
        ).thenReturn(notification);

        mockMvc.perform(
                        put(
                                "/api/notifications/{id}/read",
                                notificationId
                        )
                )
                .andExpect(status().isOk());

        verify(notificationService, times(1))
                .markAsRead(notificationId, requester);
    }


    // =====================================================
    // TEST 6
    // ACCEPT REQUEST
    // =====================================================

    @Test
    void shouldAcceptRequest() throws Exception {

        Notification notification = mock(Notification.class);

        when(
                notificationService.acceptRequest(
                        notificationId,
                        requester
                )
        ).thenReturn(notification);

        mockMvc.perform(
                        put(
                                "/api/notifications/{id}/accept",
                                notificationId
                        )
                )
                .andExpect(status().isOk());

        verify(notificationService, times(1))
                .acceptRequest(notificationId, requester);
    }


    // =====================================================
    // TEST 7
    // REJECT REQUEST
    // =====================================================

    @Test
    void shouldRejectRequest() throws Exception {

        Notification notification = mock(Notification.class);

        when(
                notificationService.rejectRequest(
                        notificationId,
                        requester
                )
        ).thenReturn(notification);

        mockMvc.perform(
                        put(
                                "/api/notifications/{id}/reject",
                                notificationId
                        )
                )
                .andExpect(status().isOk());

        verify(notificationService, times(1))
                .rejectRequest(notificationId, requester);
    }


    // =====================================================
    // TEST 8
    // DONOR MATCH NOT FOUND
    // =====================================================

    @Test
    void shouldRejectWhenDonorMatchNotFound() throws Exception {

        when(donorMatchRepository.findById(donorMatchId))
                .thenReturn(Optional.empty());

        mockMvc.perform(
                        post(
                                "/api/notifications/send/{donorMatchId}",
                                donorMatchId
                        )
                )
                .andExpect(status().isNotFound());

        verify(donorMatchRepository, times(1))
                .findById(donorMatchId);

        verify(notificationService, never())
                .sendNotification(any(DonorMatch.class));
    }
}
