
package com.bloodlink.bloodlink_backend.entity;

import com.bloodlink.bloodlink_backend.Enum.DonorConfirmationStatus;
import com.bloodlink.bloodlink_backend.Enum.DonorMatchStatus;
import com.bloodlink.bloodlink_backend.Enum.DonorMatchType;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UuidGenerator;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "donor_matches")
@Getter
@Setter
public class DonorMatch {

    @Id
    @UuidGenerator
    private UUID id;

    @ManyToOne
    @JoinColumn(name = "blood_request_id", nullable = false)
    private BloodRequest bloodRequest;

    @ManyToOne
    @JoinColumn(name = "donor_id", nullable = false)
    private Donor donor;

    @Column(nullable = false)
    private Boolean contactSharingConsent = false;

    @Column(nullable = false)
    private Boolean requesterContactSharingConsent = false;


    // Existing matching and ranking fields
    private Double distanceKm;
    private Double compatibilityScore;
    private Double availabilityScore;
    private Double donationHistoryScore;
    private Double reliabilityScore;
    private Double bloodLinkScore;
    private Double finalScore;
    private Integer rank;

    private Boolean notificationSent;
    private Boolean accepted;

    // Existing application workflow
    @Enumerated(EnumType.STRING)
    private DonorMatchStatus applicationStatus;

    @Enumerated(EnumType.STRING)
    private DonorMatchType matchType;

    @Column(length = 1000)
    private String donorMessage;

    private Boolean arrangementOffer = false;
    // Patient-Donor confirmation workflow
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private DonorConfirmationStatus patientDonorConfirmationStatus =
            DonorConfirmationStatus.NOT_SELECTED;
    // Existing request-creator final confirmation
    private Boolean finalConfirmed = false;
    private LocalDateTime finalConfirmedAt;

    // Hospital selection workflow
    @Column(nullable = false)
    private Boolean selectedByHospital = false;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private DonorConfirmationStatus donorConfirmationStatus =
            DonorConfirmationStatus.NOT_SELECTED;

    private LocalDateTime selectedAt;
    private LocalDateTime donorRespondedAt;

    @CreationTimestamp
    private LocalDateTime createdAt;

    private LocalDateTime respondedAt;
}
