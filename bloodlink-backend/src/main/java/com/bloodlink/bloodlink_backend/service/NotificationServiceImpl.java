package com.bloodlink.bloodlink_backend.service;

import com.bloodlink.bloodlink_backend.Enum.*;

import com.bloodlink.bloodlink_backend.dto.DonorApplicationRequest;
import com.bloodlink.bloodlink_backend.dto.DonorApplicationResponse;
import com.bloodlink.bloodlink_backend.entity.BloodRequest;
import com.bloodlink.bloodlink_backend.entity.Donor;
import com.bloodlink.bloodlink_backend.entity.DonorMatch;
import com.bloodlink.bloodlink_backend.entity.Hospital;
import com.bloodlink.bloodlink_backend.entity.Notification;
import com.bloodlink.bloodlink_backend.entity.User;

import com.bloodlink.bloodlink_backend.repo.BloodRequestRepository;
import com.bloodlink.bloodlink_backend.repo.DonorMatchRepository;
import com.bloodlink.bloodlink_backend.repo.DonorRepo;
import com.bloodlink.bloodlink_backend.repo.NotificationRepository;

import com.bloodlink.bloodlink_backend.util.BloodCompatibilityUtil;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class NotificationServiceImpl implements NotificationService {

    private final NotificationRepository notificationRepository;
    private final DonorMatchRepository donorMatchRepository;
    private final BloodRequestRepository bloodRequestRepository;
    private final DonorRepo donorRepo;

    public NotificationServiceImpl(
            NotificationRepository notificationRepository,
            DonorMatchRepository donorMatchRepository,
            BloodRequestRepository bloodRequestRepository,
            DonorRepo donorRepo) {

        this.notificationRepository = notificationRepository;
        this.donorMatchRepository = donorMatchRepository;
        this.bloodRequestRepository = bloodRequestRepository;
        this.donorRepo = donorRepo;
    }

    // =====================================================
    // SEND DONOR NOTIFICATION
    // =====================================================

    @Override
    public Notification sendNotification(DonorMatch donorMatch) {

        if (donorMatch == null ||
                donorMatch.getDonor() == null ||
                donorMatch.getDonor().getUser() == null ||
                donorMatch.getBloodRequest() == null) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid donor match"
            );
        }

        if (Boolean.TRUE.equals(donorMatch.getNotificationSent())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Notification has already been sent"
            );
        }

        BloodRequest bloodRequest = donorMatch.getBloodRequest();

        // Hospital may not be assigned for every blood request.
        String hospitalName = "Not assigned yet";

        if (bloodRequest.getHospital() != null) {
            hospitalName = bloodRequest.getHospital().getHospitalName();
        }

        Notification notification = new Notification();

        notification.setType("DONOR_REQUEST");
        notification.setDonorMatch(donorMatch);

        // Send notification only to the selected donor.
        notification.setRecipientUser(
                donorMatch.getDonor().getUser()
        );

        notification.setTitle("Blood Donation Request");

        notification.setMessage(
                "Urgent Blood Request\n\n" +
                        "Blood Group: " +
                        bloodRequest.getBloodGroup() + "\n" +
                        "Hospital: " +
                        hospitalName + "\n" +
                        "Units Needed: " +
                        bloodRequest.getUnitsRequired() + "\n" +
                        "Priority: " +
                        bloodRequest.getPriority()
        );

        notification.setStatus(NotificationStatus.SENT);

        // Mark this donor as notified.
        donorMatch.setNotificationSent(true);
        donorMatchRepository.save(donorMatch);

        return notificationRepository.save(notification);
    }

    // =====================================================
    // ROLE VALIDATION
    // =====================================================

    private void checkUser(User requester) {

        if (requester == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Please login first"
            );
        }

        if (requester.getRole() != Role.DONOR &&
                requester.getRole() != Role.PATIENT &&
                requester.getRole() != Role.HOSPITAL) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You cannot access notifications"
            );
        }
    }

    private void checkDonor(User requester) {

        checkUser(requester);

        if (requester.getRole() != Role.DONOR) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only donors can perform this action"
            );
        }
    }

    // =====================================================
    // GET OWNED NOTIFICATION
    // =====================================================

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

    // =====================================================
    // GET ALL NOTIFICATIONS
    // =====================================================

    @Override
    @Transactional(readOnly = true)
    public List<Notification> getAllNotifications(User requester) {

        checkUser(requester);

        return notificationRepository
                .findByRecipientUser_IdOrderByCreatedAtDesc(
                        requester.getId()
                );
    }

    // =====================================================
    // GET NOTIFICATION BY ID
    // =====================================================

    @Override
    @Transactional(readOnly = true)
    public Notification getNotificationById(
            UUID id,
            User requester) {

        return getOwnedNotification(id, requester);
    }

    // =====================================================
    // MARK AS READ
    // =====================================================

    @Override
    public Notification markAsRead(
            UUID id,
            User requester) {

        Notification notification =
                getOwnedNotification(id, requester);

        notification.setStatus(NotificationStatus.READ);
        notification.setReadAt(LocalDateTime.now());

        return notificationRepository.save(notification);
    }

    // =====================================================
    // ACCEPT APPLICATION - REQUEST CREATOR
    // =====================================================

    @Override
    public Notification acceptRequest(
            UUID id,
            User requester) {

        checkUser(requester);

        Notification notification =
                getOwnedNotification(id, requester);

        DonorMatch match = notification.getDonorMatch();

        if (match == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "This notification is not linked to a donor application"
            );
        }

        BloodRequest bloodRequest = match.getBloodRequest();

        if (bloodRequest.getRequester() == null ||
                !bloodRequest.getRequester().getId()
                        .equals(requester.getId())) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only the request creator can accept this application"
            );
        }

        if (match.getApplicationStatus() != DonorMatchStatus.PENDING) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This application has already been processed"
            );
        }

        if (bloodRequest.getStatus() != RequestStatus.PENDING &&
                bloodRequest.getStatus() != RequestStatus.MATCHING) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This blood request is no longer accepting applications"
            );
        }

        match.setApplicationStatus(DonorMatchStatus.ACCEPTED);
        match.setAccepted(true);
        match.setRespondedAt(LocalDateTime.now());

        donorMatchRepository.save(match);

        notification.setStatus(NotificationStatus.ACCEPTED);
        notificationRepository.save(notification);

        createDonorResponseNotification(
                match,
                "Your Application Was Accepted",
                "The request creator has accepted your application for blood group " +
                        bloodRequest.getBloodGroup() +
                        ". Final confirmation is still pending."
        );

        // Final confirmation is a separate operation.
        // Do not change the request status here.

        return notification;
    }

    // =====================================================
    // REJECT APPLICATION - REQUEST CREATOR
    // =====================================================

    @Override
    public Notification rejectRequest(
            UUID id,
            User requester) {

        checkUser(requester);

        Notification notification =
                getOwnedNotification(id, requester);

        DonorMatch match = notification.getDonorMatch();

        if (match == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "This notification is not linked to a donor application"
            );
        }

        BloodRequest bloodRequest = match.getBloodRequest();

        if (bloodRequest.getRequester() == null ||
                !bloodRequest.getRequester().getId()
                        .equals(requester.getId())) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only the request creator can reject this application"
            );
        }

        if (match.getApplicationStatus() != DonorMatchStatus.PENDING) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This application has already been processed"
            );
        }

        match.setApplicationStatus(DonorMatchStatus.REJECTED);
        match.setAccepted(false);
        match.setRespondedAt(LocalDateTime.now());

        donorMatchRepository.save(match);

        notification.setStatus(NotificationStatus.REJECTED);
        notificationRepository.save(notification);

        createDonorResponseNotification(
                match,
                "Your Application Was Rejected",
                "The request creator has rejected your application for blood group " +
                        bloodRequest.getBloodGroup() + "."
        );

        return notification;
    }

    // =====================================================
    // FINAL CONFIRMATION - REQUEST CREATOR
    // =====================================================

    @Override
    public Notification finalConfirmApplication(
            UUID matchId,
            User requester) {

        checkUser(requester);

        DonorMatch match =
                donorMatchRepository.findById(matchId)
                        .orElseThrow(() -> new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Donor application not found"
                        ));

        BloodRequest bloodRequest =
                bloodRequestRepository.findByIdForUpdate(
                        match.getBloodRequest().getId()
                ).orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Blood request not found"
                ));

        if (bloodRequest.getRequester() == null ||
                !bloodRequest.getRequester().getId()
                        .equals(requester.getId())) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only the request creator can confirm this application"
            );
        }

        if (match.getApplicationStatus() != DonorMatchStatus.ACCEPTED ||
                !Boolean.TRUE.equals(match.getAccepted())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Accept the application before final confirmation"
            );
        }

        if (match.getMatchType() != DonorMatchType.MATCHING) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "An arrangement offer cannot be confirmed as a direct donation"
            );
        }

        if (Boolean.TRUE.equals(match.getFinalConfirmed())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This application has already been finally confirmed"
            );
        }

        if (bloodRequest.getStatus() != RequestStatus.PENDING &&
                bloodRequest.getStatus() != RequestStatus.MATCHING) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This blood request is no longer available for confirmation"
            );
        }
        match.setFinalConfirmed(true);
        match.setFinalConfirmedAt(LocalDateTime.now());

        donorMatchRepository.save(match);
        Notification donorNotification = new Notification();
        donorNotification.setType("APPLICATION_CONFIRMED");

        donorNotification.setDonorMatch(match);
        donorNotification.setRecipientUser(
                match.getDonor().getUser()
        );

        donorNotification.setTitle("Donation Finally Confirmed");

        donorNotification.setMessage(
                "The request creator has finally confirmed your application. " +
                        "Please provide consent before your contact details are shared."
        );

        donorNotification.setStatus(NotificationStatus.SENT);

        return notificationRepository.save(donorNotification);
    }

    // =====================================================
    // DONOR RESPONSE NOTIFICATION
    // =====================================================

    private void createDonorResponseNotification(
            DonorMatch match,
            String title,
            String message) {

        Notification donorNotification = new Notification();
        donorNotification.setType("APPLICATION_RESPONSE");

        donorNotification.setDonorMatch(match);
        donorNotification.setRecipientUser(
                match.getDonor().getUser()
        );

        donorNotification.setTitle(title);
        donorNotification.setMessage(message);
        donorNotification.setStatus(NotificationStatus.SENT);

        notificationRepository.save(donorNotification);
    }

    // =====================================================
    // DONOR CONSENT TO SHARE CONTACT DETAILS
    // =====================================================

    @Override
    public Notification shareContactDetails(
            UUID notificationId,
            User requester) {

        checkDonor(requester);

        Notification notification =
                getOwnedNotification(notificationId, requester);

        DonorMatch match = notification.getDonorMatch();

        if (match == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "This notification is not linked to a donor match"
            );
        }

        if (match.getDonor() == null ||
                match.getDonor().getUser() == null ||
                !match.getDonor().getUser().getId()
                        .equals(requester.getId())) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You cannot share another donor's contact details"
            );
        }

        if (!Boolean.TRUE.equals(match.getAccepted())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Accept the blood request before sharing contact details"
            );
        }

        if (!Boolean.TRUE.equals(match.getFinalConfirmed())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "The request creator must finally confirm before contact sharing"
            );
        }

        match.setContactSharingConsent(true);

        donorMatchRepository.save(match);

        return notification;
    }

    // =====================================================
    // HOSPITAL SELECTS A DONOR
    // =====================================================

    @Override
    public Notification selectDonorByHospital(
            UUID matchId,
            User requester) {

        checkUser(requester);

        if (requester.getRole() != Role.HOSPITAL) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only hospitals can select donors"
            );
        }

        DonorMatch match = donorMatchRepository.findById(matchId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Donor application not found"
                ));

        BloodRequest bloodRequest =
                bloodRequestRepository.findByIdForUpdate(
                        match.getBloodRequest().getId()
                ).orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Blood request not found"
                ));

        // Verify that this request belongs to this hospital.
        if (bloodRequest.getHospital() == null ||
                bloodRequest.getHospital().getUser() == null ||
                !bloodRequest.getHospital().getUser().getId()
                        .equals(requester.getId())) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You can select donors only for your hospital's requests"
            );
        }

        // Hospital selection is only for hospital-owned requests.
        if (bloodRequest.getRequester() == null ||
                bloodRequest.getRequester().getRole() != Role.HOSPITAL) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "This request is not owned by the hospital"
            );
        }

        if (bloodRequest.getStatus() != RequestStatus.PENDING &&
                bloodRequest.getStatus() != RequestStatus.MATCHING) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This request is no longer accepting donor selections"
            );
        }

        // Require an application already accepted by the request creator.
        if (match.getApplicationStatus() != DonorMatchStatus.ACCEPTED ||
                !Boolean.TRUE.equals(match.getAccepted())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Accept the donor application before selecting the donor"
            );
        }

        // Do not allow another pending or confirmed hospital selection.
        boolean pendingSelection =
                donorMatchRepository
                        .findFirstByBloodRequest_IdAndSelectedByHospitalTrueAndDonorConfirmationStatus(
                                bloodRequest.getId(),
                                DonorConfirmationStatus.PENDING
                        ).isPresent();

        boolean confirmedSelection =
                donorMatchRepository
                        .findFirstByBloodRequest_IdAndSelectedByHospitalTrueAndDonorConfirmationStatus(
                                bloodRequest.getId(),
                                DonorConfirmationStatus.CONFIRMED
                        ).isPresent();

        if (pendingSelection || confirmedSelection) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Another donor is already selected or has confirmed"
            );
        }

        match.setSelectedByHospital(true);
        match.setDonorConfirmationStatus(
                DonorConfirmationStatus.PENDING
        );
        match.setSelectedAt(LocalDateTime.now());

        donorMatchRepository.save(match);

        Notification donorNotification = new Notification();
        donorNotification.setType("HOSPITAL_SELECTION");

        donorNotification.setDonorMatch(match);
        donorNotification.setRecipientUser(
                match.getDonor().getUser()
        );
        donorNotification.setTitle("Hospital Selected You");
        donorNotification.setMessage(
                "The hospital has selected you for a blood donation request.\n\n" +
                        "Blood Group: " + bloodRequest.getBloodGroup() + "\n" +
                        "Units Required: " + bloodRequest.getUnitsRequired() + "\n\n" +
                        "Please confirm or decline this selection."
        );
        donorNotification.setStatus(NotificationStatus.SENT);

        return notificationRepository.save(donorNotification);
    }

    // =====================================================
    // SELECTED DONOR CONFIRMS
    // =====================================================

    @Override
    public Notification confirmHospitalSelection(
            UUID notificationId,
            User requester) {

        checkDonor(requester);

        Notification notification =
                getOwnedNotification(notificationId, requester);

        DonorMatch match = notification.getDonorMatch();

        if (match == null ||
                !Boolean.TRUE.equals(match.getSelectedByHospital()) ||
                match.getDonorConfirmationStatus() !=
                        DonorConfirmationStatus.PENDING) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "There is no pending hospital selection for this notification"
            );
        }

        if (match.getDonor() == null ||
                match.getDonor().getUser() == null ||
                !match.getDonor().getUser().getId()
                        .equals(requester.getId())) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You cannot confirm another donor's selection"
            );
        }

        BloodRequest bloodRequest =
                bloodRequestRepository.findByIdForUpdate(
                        match.getBloodRequest().getId()
                ).orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Blood request not found"
                ));

        if (bloodRequest.getStatus() != RequestStatus.PENDING &&
                bloodRequest.getStatus() != RequestStatus.MATCHING) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This blood request is no longer available"
            );
        }

        match.setDonorConfirmationStatus(
                DonorConfirmationStatus.CONFIRMED
        );
        match.setDonorRespondedAt(LocalDateTime.now());

        donorMatchRepository.save(match);

        // Request moves to IN_PROGRESS only after donor confirmation.
        bloodRequest.setStatus(RequestStatus.IN_PROGRESS);
        bloodRequestRepository.save(bloodRequest);

        notification.setStatus(NotificationStatus.ACCEPTED);

        return notificationRepository.save(notification);
    }

    // =====================================================
    // SELECTED DONOR DECLINES
    // =====================================================

    @Override
    public Notification declineHospitalSelection(
            UUID notificationId,
            User requester) {

        checkDonor(requester);

        Notification notification =
                getOwnedNotification(notificationId, requester);

        DonorMatch match = notification.getDonorMatch();

        if (match == null ||
                !Boolean.TRUE.equals(match.getSelectedByHospital()) ||
                match.getDonorConfirmationStatus() !=
                        DonorConfirmationStatus.PENDING) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "There is no pending hospital selection to decline"
            );
        }

        if (match.getDonor() == null ||
                match.getDonor().getUser() == null ||
                !match.getDonor().getUser().getId()
                        .equals(requester.getId())) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You cannot decline another donor's selection"
            );
        }

        match.setDonorConfirmationStatus(
                DonorConfirmationStatus.DECLINED
        );
        match.setDonorRespondedAt(LocalDateTime.now());

        donorMatchRepository.save(match);

        // Keep the request open so the hospital can select another donor.
        notification.setStatus(NotificationStatus.REJECTED);

        return notificationRepository.save(notification);
    }

    // =====================================================
    // CREATE PATIENT NOTIFICATION
    // =====================================================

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
        patientNotification.setType("PATIENT_UPDATE");

        patientNotification.setDonorMatch(match);
        patientNotification.setRecipientUser(patient);
        patientNotification.setTitle(title);
        patientNotification.setMessage(message);
        patientNotification.setStatus(NotificationStatus.SENT);

        notificationRepository.save(patientNotification);
    }

    // =====================================================
    // CREATE HOSPITAL NOTIFICATION
    // =====================================================

    private void createHospitalNotification(DonorMatch match) {

        BloodRequest bloodRequest = match.getBloodRequest();

        Hospital hospital = bloodRequest.getHospital();

        if (hospital == null || hospital.getUser() == null) {
            return;
        }

        Notification hospitalNotification = new Notification();
        hospitalNotification.setType("HOSPITAL_UPDATE");

        hospitalNotification.setDonorMatch(match);
        hospitalNotification.setRecipientUser(hospital.getUser());

        hospitalNotification.setTitle(
                "Donor Accepted Blood Request"
        );

        hospitalNotification.setMessage(
                "A donor has accepted your blood request.\n\n" +
                        "Blood Group: " +
                        bloodRequest.getBloodGroup() + "\n" +
                        "Units Required: " +
                        bloodRequest.getUnitsRequired() + "\n" +
                        "Patient: " +
                        bloodRequest.getPatientName() + "\n" +
                        "Please open the request details to view the donor response."
        );

        hospitalNotification.setStatus(NotificationStatus.SENT);

        notificationRepository.save(hospitalNotification);
    }

    // =====================================================
    // APPLY TO BLOOD REQUEST - DONOR ONLY
    // =====================================================

    @Override
    public DonorMatch applyToRequest(
            UUID requestId,
            DonorApplicationRequest application,
            User requester) {

        checkDonor(requester);

        if (application == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Application details are required"
            );
        }

        // Lock request to prevent concurrent application decisions.
        BloodRequest bloodRequest =
                bloodRequestRepository.findByIdForUpdate(requestId)
                        .orElseThrow(() -> new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Blood request not found"
                        ));

        // Donor cannot apply to their own request.
        if (bloodRequest.getRequester() == null ||
                bloodRequest.getRequester().getId()
                        .equals(requester.getId())) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You cannot apply to your own blood request"
            );
        }

        // Only active requests can receive applications.
        if (bloodRequest.getStatus() != RequestStatus.PENDING &&
                bloodRequest.getStatus() != RequestStatus.MATCHING) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This blood request is not accepting applications"
            );
        }

        Donor donor = donorRepo.findByUser(requester)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Complete your donor profile before applying"
                ));

        // Find an existing automatically generated match.
        // Reuse it instead of creating a duplicate record.
        DonorMatch match =
                donorMatchRepository
                        .findByBloodRequest_IdAndDonor_Id(
                                requestId,
                                donor.getId()
                        )
                        .orElse(null);

        // Reject only if an actual application already exists.
        // NOT_APPLIED means the donor is only ranked and has not applied yet.
        if (match != null &&
                match.getApplicationStatus() != null &&
                match.getApplicationStatus() != DonorMatchStatus.NOT_APPLIED) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "You have already applied to this request"
            );
        }

        boolean compatible = BloodCompatibilityUtil.isCompatible(
                donor.getBloodGroup(),
                bloodRequest.getBloodGroup()
        );

        boolean arrangementOffer =
                Boolean.TRUE.equals(application.getArrangementOffer());

        // Matching donor must be available and meet
        // the 90-day donation interval rule.
        if (compatible) {

            if (!Boolean.TRUE.equals(donor.getAvailable())) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "You are currently unavailable to donate"
                );
            }

            if (donor.getLastDonationDate() != null &&
                    donor.getLastDonationDate()
                            .plusDays(90)
                            .isAfter(LocalDate.now())) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "You are not yet eligible under the 90-day donation interval"
                );
            }

        } else if (!arrangementOffer) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Your blood group is not compatible. Enable the arrangement offer to apply."
            );
        }

        // Create a new match only when no automatic match exists.
        if (match == null) {
            match = new DonorMatch();
        }

        match.setBloodRequest(bloodRequest);
        match.setDonor(donor);

        match.setMatchType(
                compatible
                        ? DonorMatchType.MATCHING
                        : DonorMatchType.NON_MATCHING
        );

        match.setApplicationStatus(DonorMatchStatus.PENDING);
        match.setDonorMessage(application.getMessage());
        match.setArrangementOffer(arrangementOffer);

        match.setAccepted(false);
        match.setNotificationSent(false);
        match.setContactSharingConsent(false);
        match.setFinalConfirmed(false);

        DonorMatch savedMatch =
                donorMatchRepository.save(match);

        // Notify the actual request creator, irrespective of role.
        User recipient = bloodRequest.getRequester();

        Notification notification = new Notification();
        notification.setType("DONOR_APPLICATION");

        notification.setDonorMatch(savedMatch);
        notification.setRecipientUser(recipient);

        notification.setTitle(
                compatible
                        ? "New Compatible Donor Application"
                        : "New Donor Arrangement Offer"
        );

        notification.setMessage(
                "A donor has applied to your blood request.\n\n" +
                        "Donor: " + requester.getName() + "\n" +
                        "Donor Blood Group: " + donor.getBloodGroup() + "\n" +
                        "Required Blood Group: " +
                        bloodRequest.getBloodGroup() + "\n" +
                        "Application Type: " +
                        (compatible ? "MATCHING" : "NON_MATCHING") + "\n" +
                        "Arrangement Offer: " + arrangementOffer + "\n" +
                        "Donor Message: " +
                        (application.getMessage() == null ||
                                application.getMessage().isBlank()
                                ? "No additional message"
                                : application.getMessage())
        );

        notification.setStatus(NotificationStatus.SENT);

        notificationRepository.save(notification);

        return savedMatch;
    }

    // =====================================================
    // GET APPLICATIONS FOR REQUEST
    // =====================================================

    @Override
    @Transactional(readOnly = true)
    public List<DonorApplicationResponse> getApplicationsForRequest(
            UUID requestId,
            User requester) {

        checkUser(requester);

        BloodRequest bloodRequest =
                bloodRequestRepository.findById(requestId)
                        .orElseThrow(() -> new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Blood request not found"
                        ));

        // Verify request ownership.
        boolean isOwner = false;

        if (requester.getRole() == Role.PATIENT) {

            isOwner =
                    bloodRequest.getRequester() != null &&
                            bloodRequest.getRequester().getRole() == Role.PATIENT &&
                            bloodRequest.getRequester().getId()
                                    .equals(requester.getId());

        } else if (requester.getRole() == Role.HOSPITAL) {

            isOwner =
                    bloodRequest.getRequester() != null &&
                            bloodRequest.getRequester().getRole() == Role.HOSPITAL &&
                            bloodRequest.getHospital() != null &&
                            bloodRequest.getHospital().getUser() != null &&
                            bloodRequest.getHospital().getUser().getId()
                                    .equals(requester.getId());
        }

        if (!isOwner) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You cannot view applications for this request"
            );
        }

        List<DonorMatch> applications =
                donorMatchRepository
                        .findByBloodRequest_IdAndApplicationStatusInOrderByCreatedAtDesc(
                                requestId,
                                List.of(
                                        DonorMatchStatus.PENDING,
                                        DonorMatchStatus.ACCEPTED,
                                        DonorMatchStatus.REJECTED
                                )
                        );

        return applications.stream().map(match -> {

            DonorApplicationResponse response =
                    new DonorApplicationResponse();

            response.setMatchId(match.getId());
            response.setRequestId(requestId);
            response.setDonorId(match.getDonor().getId());

            response.setDonorName(
                    match.getDonor().getUser().getName()
            );

            response.setBloodGroup(
                    match.getDonor().getBloodGroup()
            );

            response.setCity(match.getDonor().getCity());
            response.setState(match.getDonor().getState());
            response.setAvailable(match.getDonor().getAvailable());

            response.setApplicationStatus(
                    match.getApplicationStatus()
            );

            response.setMatchType(match.getMatchType());
            response.setArrangementOffer(match.getArrangementOffer());
            response.setDonorMessage(match.getDonorMessage());

            response.setSelectedByHospital(
                    match.getSelectedByHospital()
            );

            response.setDonorConfirmationStatus(
                    match.getDonorConfirmationStatus()
            );

            response.setCreatedAt(match.getCreatedAt());

            // Fetch notification ID belonging to the request creator.
            notificationRepository
                    .findFirstByDonorMatch_IdAndRecipientUser_IdOrderByCreatedAtDesc(
                            match.getId(),
                            requester.getId()
                    )
                    .ifPresent(notification ->
                            response.setNotificationId(notification.getId())
                    );

            return response;

        }).toList();
    }
    // =====================================================
// PATIENT-DONOR: DONOR CONFIRMS PATIENT CONFIRMATION
// =====================================================

    @Override
    public Notification confirmPatientDonation(
            UUID notificationId,
            User requester) {

        checkDonor(requester);

        Notification notification =
                getOwnedNotification(notificationId, requester);

        if (!"APPLICATION_CONFIRMED".equals(notification.getType())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "This is not a patient donation confirmation"
            );
        }

        DonorMatch match = notification.getDonorMatch();

        if (match == null ||
                match.getDonor() == null ||
                match.getDonor().getUser() == null ||
                !match.getDonor().getUser().getId()
                        .equals(requester.getId())) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You cannot confirm another donor's application"
            );
        }

        if (!Boolean.TRUE.equals(match.getFinalConfirmed()) ||
                match.getApplicationStatus() != DonorMatchStatus.ACCEPTED) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "The patient must confirm your application first"
            );
        }

        if (match.getPatientDonorConfirmationStatus() !=
                DonorConfirmationStatus.NOT_SELECTED) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "You have already responded to this confirmation"
            );
        }

        BloodRequest bloodRequest =
                bloodRequestRepository.findByIdForUpdate(
                        match.getBloodRequest().getId()
                ).orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Blood request not found"
                ));

        if (bloodRequest.getStatus() != RequestStatus.PENDING &&
                bloodRequest.getStatus() != RequestStatus.MATCHING) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This blood request is no longer available"
            );
        }

        match.setPatientDonorConfirmationStatus(
                DonorConfirmationStatus.CONFIRMED
        );

        match.setDonorRespondedAt(LocalDateTime.now());

        donorMatchRepository.save(match);

        bloodRequest.setStatus(RequestStatus.IN_PROGRESS);
        bloodRequestRepository.save(bloodRequest);

        notification.setStatus(NotificationStatus.ACCEPTED);

        notificationRepository.save(notification);

        createPatientNotification(
                match,
                "Donor Confirmed Your Request",
                "The donor has confirmed your donation request."
        );

        return notification;
    }


// =====================================================
// PATIENT-DONOR: DONOR DECLINES PATIENT CONFIRMATION
// =====================================================

    @Override
    public Notification declinePatientDonation(
            UUID notificationId,
            User requester) {

        checkDonor(requester);

        Notification notification =
                getOwnedNotification(notificationId, requester);

        if (!"APPLICATION_CONFIRMED".equals(notification.getType())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "This is not a patient donation confirmation"
            );
        }

        DonorMatch match = notification.getDonorMatch();

        if (match == null ||
                match.getDonor() == null ||
                match.getDonor().getUser() == null ||
                !match.getDonor().getUser().getId()
                        .equals(requester.getId())) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You cannot decline another donor's application"
            );
        }

        if (!Boolean.TRUE.equals(match.getFinalConfirmed()) ||
                match.getApplicationStatus() != DonorMatchStatus.ACCEPTED) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "The patient must confirm your application first"
            );
        }

        if (match.getPatientDonorConfirmationStatus() !=
                DonorConfirmationStatus.NOT_SELECTED) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "You have already responded to this confirmation"
            );
        }

        match.setPatientDonorConfirmationStatus(
                DonorConfirmationStatus.DECLINED
        );

        match.setDonorRespondedAt(LocalDateTime.now());

        donorMatchRepository.save(match);

        notification.setStatus(NotificationStatus.REJECTED);

        notificationRepository.save(notification);

        createPatientNotification(
                match,
                "Donor Declined Your Request",
                "The donor has declined the donation confirmation. "
                        + "You can consider another donor."
        );

        return notification;
    }
}