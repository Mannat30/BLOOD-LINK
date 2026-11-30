package com.bloodlink.bloodlink_backend.controller;

import com.bloodlink.bloodlink_backend.entity.DonorMatch;
import com.bloodlink.bloodlink_backend.entity.Notification;
import com.bloodlink.bloodlink_backend.entity.User;
import com.bloodlink.bloodlink_backend.repo.DonorMatchRepository;
import com.bloodlink.bloodlink_backend.service.NotificationService;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService notificationService;
    private final DonorMatchRepository donorMatchRepository;

    public NotificationController(
            NotificationService notificationService,
            DonorMatchRepository donorMatchRepository) {
        this.notificationService = notificationService;
        this.donorMatchRepository = donorMatchRepository;
    }

    @PostMapping("/send/{donorMatchId}")
    public Notification sendNotification(
            @PathVariable UUID donorMatchId) {

        DonorMatch donorMatch = donorMatchRepository.findById(donorMatchId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Donor match not found"
                ));

        return notificationService.sendNotification(donorMatch);
    }

    @GetMapping
    public List<Notification> getAllNotifications(
            @AuthenticationPrincipal User requester) {
        return notificationService.getAllNotifications(requester);
    }

    @GetMapping("/{id}")
    public Notification getNotification(
            @PathVariable UUID id,
            @AuthenticationPrincipal User requester) {
        return notificationService.getNotificationById(id, requester);
    }

    @PutMapping("/{id}/read")
    public Notification markAsRead(
            @PathVariable UUID id,
            @AuthenticationPrincipal User requester) {
        return notificationService.markAsRead(id, requester);
    }

    @PutMapping("/{id}/accept")
    public Notification acceptRequest(
            @PathVariable UUID id,
            @AuthenticationPrincipal User requester) {
        return notificationService.acceptRequest(id, requester);
    }

    @PutMapping("/{id}/reject")
    public Notification rejectRequest(
            @PathVariable UUID id,
            @AuthenticationPrincipal User requester) {
        return notificationService.rejectRequest(id, requester);
    }
}