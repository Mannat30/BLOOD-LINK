
package com.bloodlink.bloodlink_backend.controller;

import com.bloodlink.bloodlink_backend.dto.DonorApplicationRequest;
import com.bloodlink.bloodlink_backend.entity.DonorMatch;
import com.bloodlink.bloodlink_backend.entity.Notification;
import com.bloodlink.bloodlink_backend.entity.User;
import com.bloodlink.bloodlink_backend.service.NotificationService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.core.MethodParameter;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

import java.util.List;
import java.util.UUID;
import java.util.Optional;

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
    private User requester;

    @InjectMocks
    private NotificationController notificationController;

    private MockMvc mockMvc;

    private UUID requestId;
    private UUID notificationId;

    @BeforeEach
    void setUp() {

        requestId = UUID.randomUUID();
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

    // ==========================================
    // TEST 1: DONOR APPLIES TO BLOOD REQUEST
    // ==========================================

    @Test
    void shouldApplyToRequest() throws Exception {

        DonorMatch donorMatch = mock(
                DonorMatch.class,
                RETURNS_DEEP_STUBS
        );

        UUID matchId = UUID.randomUUID();
        UUID donorId = UUID.randomUUID();

        when(donorMatch.getId()).thenReturn(matchId);
        when(donorMatch.getBloodRequest().getId())
                .thenReturn(requestId);
        when(donorMatch.getDonor().getId())
                .thenReturn(donorId);

        when(notificationService.applyToRequest(
                eq(requestId),
                any(DonorApplicationRequest.class),
                eq(requester)
        )).thenReturn(donorMatch);

        mockMvc.perform(
                        post("/api/notifications/apply/{requestId}", requestId)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                {
                                    "message": "I am ready to donate",
                                    "arrangementOffer": false
                                }
                                """)
                )
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.matchId").value(matchId.toString()))
                .andExpect(jsonPath("$.requestId").value(requestId.toString()))
                .andExpect(jsonPath("$.donorId").value(donorId.toString()));

        verify(notificationService, times(1)).applyToRequest(
                eq(requestId),
                any(DonorApplicationRequest.class),
                eq(requester)
        );
    }

    // ==========================================
    // TEST 2: GET ALL NOTIFICATIONS
    // ==========================================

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

    // ==========================================
    // TEST 3: EMPTY NOTIFICATION LIST
    // ==========================================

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

    // ==========================================
    // TEST 4: GET NOTIFICATION BY ID
    // ==========================================

    @Test
    void shouldGetNotificationById() throws Exception {

        Notification notification = mock(Notification.class);

        when(notificationService.getNotificationById(
                notificationId,
                requester
        )).thenReturn(notification);

        mockMvc.perform(
                        get("/api/notifications/{id}", notificationId)
                )
                .andExpect(status().isOk());

        verify(notificationService, times(1))
                .getNotificationById(notificationId, requester);
    }

    // ==========================================
    // TEST 5: MARK NOTIFICATION AS READ
    // ==========================================

    @Test
    void shouldMarkNotificationAsRead() throws Exception {

        Notification notification = mock(Notification.class);

        when(notificationService.markAsRead(
                notificationId,
                requester
        )).thenReturn(notification);

        mockMvc.perform(
                        put("/api/notifications/{id}/read", notificationId)
                )
                .andExpect(status().isOk());

        verify(notificationService, times(1))
                .markAsRead(notificationId, requester);
    }

    // ==========================================
    // TEST 6: ACCEPT DONOR APPLICATION
    // ==========================================

    @Test
    void shouldAcceptRequest() throws Exception {

        Notification notification = mock(Notification.class);

        when(notificationService.acceptRequest(
                notificationId,
                requester
        )).thenReturn(notification);

        mockMvc.perform(
                        put("/api/notifications/{id}/accept", notificationId)
                )
                .andExpect(status().isOk());

        verify(notificationService, times(1))
                .acceptRequest(notificationId, requester);
    }

    // ==========================================
    // TEST 7: REJECT DONOR APPLICATION
    // ==========================================

    @Test
    void shouldRejectRequest() throws Exception {

        Notification notification = mock(Notification.class);

        when(notificationService.rejectRequest(
                notificationId,
                requester
        )).thenReturn(notification);

        mockMvc.perform(
                        put("/api/notifications/{id}/reject", notificationId)
                )
                .andExpect(status().isOk());

        verify(notificationService, times(1))
                .rejectRequest(notificationId, requester);
    }
}
