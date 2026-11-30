package com.bloodlink.bloodlink_backend.service;

import com.bloodlink.bloodlink_backend.entity.DonorMatch;
import com.bloodlink.bloodlink_backend.entity.Notification;
import com.bloodlink.bloodlink_backend.entity.User;

import java.util.List;
import java.util.UUID;

public interface NotificationService {

    Notification sendNotification(DonorMatch donorMatch);

    List<Notification> getAllNotifications(User requester);

    Notification getNotificationById(UUID id, User requester);

    Notification markAsRead(UUID id, User requester);

    Notification acceptRequest(UUID id, User requester);

    Notification rejectRequest(UUID id, User requester);
}