
package com.bloodlink.bloodlink_backend.service;

import com.bloodlink.bloodlink_backend.dto.DonorApplicationRequest;
import com.bloodlink.bloodlink_backend.dto.DonorApplicationResponse;
import com.bloodlink.bloodlink_backend.entity.DonorMatch;
import com.bloodlink.bloodlink_backend.entity.Notification;
import com.bloodlink.bloodlink_backend.entity.User;

import java.util.List;
import java.util.UUID;

public interface NotificationService {

    Notification sendNotification(DonorMatch donorMatch);
    Notification finalConfirmApplication(UUID matchId, User requester);
    List<Notification> getAllNotifications(User requester);
    DonorMatch applyToRequest(
            java.util.UUID requestId,
            DonorApplicationRequest application,
            User requester
    );
    Notification getNotificationById(
            UUID id,
            User requester
    );

    Notification markAsRead(
            UUID id,
            User requester
    );

    Notification acceptRequest(
            UUID id,
            User requester
    );

    Notification rejectRequest(
            UUID id,
            User requester
    );
    // Hospital selects a donor for a hospital-owned request
    Notification selectDonorByHospital(
            UUID matchId,

            User requester
    );
    List<DonorApplicationResponse> getApplicationsForRequest(
            UUID requestId,
            User requester
    );

    // Selected donor confirms the hospital's selection
    Notification confirmHospitalSelection(
            UUID notificationId,
            User requester
    );

    // Selected donor declines the hospital's selection
    Notification declineHospitalSelection(
            UUID notificationId,
            User requester
    );

    // Donor gives consent to share contact details
    Notification shareContactDetails(
            UUID notificationId,
            User requester
    );
    // Patient-Donor: donor confirms the patient's final confirmation
    Notification confirmPatientDonation(
            UUID notificationId,
            User requester
    );

    // Patient-Donor: donor declines the patient's final confirmation
    Notification declinePatientDonation(
            UUID notificationId,
            User requester
    );
}
