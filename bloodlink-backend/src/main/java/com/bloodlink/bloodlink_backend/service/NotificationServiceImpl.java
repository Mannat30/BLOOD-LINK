package com.bloodlink.bloodlink_backend.service;

import com.bloodlink.bloodlink_backend.Enum.NotificationStatus;
import com.bloodlink.bloodlink_backend.Enum.Role;
import com.bloodlink.bloodlink_backend.entity.BloodRequest;
import com.bloodlink.bloodlink_backend.entity.DonorMatch;
import com.bloodlink.bloodlink_backend.entity.Notification;
import com.bloodlink.bloodlink_backend.entity.User;
import com.bloodlink.bloodlink_backend.repo.DonorMatchRepository;
import com.bloodlink.bloodlink_backend.repo.NotificationRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class NotificationServiceImpl implements NotificationService {

    private final NotificationRepository notificationRepository;
    private final DonorMatchRepository donorMatchRepository;

    public NotificationServiceImpl(
            NotificationRepository notificationRepository,
            DonorMatchRepository donorMatchRepository) {

        this.notificationRepository = notificationRepository;
        this.donorMatchRepository = donorMatchRepository;
    }

    // Send a new blood request notification to the matched donor
    @Override
    public Notification sendNotification(DonorMatch donorMatch) {

        Notification notification = new Notification();

        notification.setDonorMatch(donorMatch);
        notification.setRecipientUser(
                donorMatch.getDonor().getUser()
        );

        notification.setTitle("Blood Donation Request");

        notification.setMessage(
                "Urgent Blood Request\n\n" +
                        "Blood Group: " +
                        donorMatch.getBloodRequest().getBloodGroup() + "\n" +
                        "Hospital: " +
                        donorMatch.getBloodRequest()
                                .getHospital().getHospitalName() + "\n" +
                        "Units Needed: " +
                        donorMatch.getBloodRequest().getUnitsRequired() + "\n" +
                        "Priority: " +
                        donorMatch.getBloodRequest().getPriority()
        );

        notification.setStatus(NotificationStatus.SENT);

        donorMatch.setNotificationSent(true);
        donorMatchRepository.save(donorMatch);

        return notificationRepository.save(notification);
    }

    // Only patients and donors can access this notification system
    private void checkUser(User requester) {

        if (requester == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Please login first"
            );
        }

        if (requester.getRole() != Role.DONOR &&
                requester.getRole() != Role.PATIENT) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You cannot access notifications"
            );
        }
    }

    // Ensure the notification belongs to the logged-in user
    private Notification getOwnedNotification(
            UUID id,
            User requester) {

        checkUser(requester);

        return notificationRepository
                .findByIdAndRecipientUser_Id(
                        id,
                        requester.getId()
                )
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Notification not found"
                ));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Notification> getAllNotifications(User requester) {

        checkUser(requester);

        return notificationRepository
                .findByRecipientUser_IdOrderByCreatedAtDesc(
                        requester.getId()
                );
    }

    @Override
    @Transactional(readOnly = true)
    public Notification getNotificationById(
            UUID id,
            User requester) {

        return getOwnedNotification(id, requester);
    }

    @Override
    public Notification markAsRead(UUID id, User requester) {

        Notification notification =
                getOwnedNotification(id, requester);

        notification.setStatus(NotificationStatus.READ);
        notification.setReadAt(LocalDateTime.now());

        return notificationRepository.save(notification);
    }

    // Donor accepts the request; patient receives an update
    @Override
    public Notification acceptRequest(UUID id, User requester) {

        checkDonor(requester);

        Notification notification =
                getOwnedNotification(id, requester);

        DonorMatch match = notification.getDonorMatch();

        if (Boolean.TRUE.equals(match.getAccepted())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This request has already been accepted"
            );
        }

        match.setAccepted(true);
        match.setRespondedAt(LocalDateTime.now());

        donorMatchRepository.save(match);

        notification.setStatus(NotificationStatus.ACCEPTED);
        notificationRepository.save(notification);

        createPatientNotification(
                match,
                "Donor Accepted Your Request",
                "Good news! A donor has accepted your blood request for " +
                        match.getBloodRequest().getBloodGroup() + "."
        );

        return notification;
    }

    // Donor rejects the request; patient receives an update
    @Override
    public Notification rejectRequest(UUID id, User requester) {

        checkDonor(requester);

        Notification notification =
                getOwnedNotification(id, requester);

        DonorMatch match = notification.getDonorMatch();

        if (match.getRespondedAt() != null) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This request has already been responded to"
            );
        }

        match.setAccepted(false);
        match.setRespondedAt(LocalDateTime.now());

        donorMatchRepository.save(match);

        notification.setStatus(NotificationStatus.REJECTED);
        notificationRepository.save(notification);

        createPatientNotification(
                match,
                "Donor Could Not Accept Your Request",
                "A matched donor was unable to accept your blood request. " +
                        "Your request may still be matched with other donors."
        );

        return notification;
    }

    private void checkDonor(User requester) {

        checkUser(requester);

        if (requester.getRole() != Role.DONOR) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only donors can accept or reject blood requests"
            );
        }
    }

    // Create a separate notification for the patient who created the request
    private void createPatientNotification(
            DonorMatch match,
            String title,
            String message) {

        BloodRequest bloodRequest = match.getBloodRequest();

        User patient = bloodRequest.getRequester();

        if (patient == null ||
                patient.getRole() != Role.PATIENT) {
            return;
        }

        Notification patientNotification = new Notification();

        patientNotification.setDonorMatch(match);
        patientNotification.setRecipientUser(patient);
        patientNotification.setTitle(title);
        patientNotification.setMessage(message);
        patientNotification.setStatus(NotificationStatus.SENT);

        notificationRepository.save(patientNotification);
    }
}