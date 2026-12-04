
package com.bloodlink.bloodlink_backend.service;

import com.bloodlink.bloodlink_backend.Enum.DonorMatchStatus;
import com.bloodlink.bloodlink_backend.entity.BloodRequest;
import com.bloodlink.bloodlink_backend.entity.Donor;
import com.bloodlink.bloodlink_backend.entity.DonorMatch;
import com.bloodlink.bloodlink_backend.repo.DonorMatchRepository;
import com.bloodlink.bloodlink_backend.repo.DonorRepo;
import com.bloodlink.bloodlink_backend.util.BloodCompatibilityUtil;
import com.bloodlink.bloodlink_backend.util.ScoreCalculator;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
public class MatchingServiceImp implements MatchingService {

    private final DonorRepo donorRepo;
    private final DonorMatchRepository donorMatchRepository;

    public MatchingServiceImp(
            DonorRepo donorRepo,
            DonorMatchRepository donorMatchRepository) {

        this.donorRepo = donorRepo;
        this.donorMatchRepository = donorMatchRepository;
    }

    // =====================================================
    // FIND ELIGIBLE DONORS
    // =====================================================

    @Override
    public List<Donor> findEligibleDonors(BloodRequest request) {

        List<Donor> donors = donorRepo.findByAvailableTrue();

        List<Donor> eligibleDonors = new ArrayList<>();

        for (Donor donor : donors) {

            if (!BloodCompatibilityUtil.isCompatible(
                    donor.getBloodGroup(),
                    request.getBloodGroup())) {

                continue;
            }

            // Check 90-day donation gap
            if (donor.getLastDonationDate() != null) {

                long days = ChronoUnit.DAYS.between(
                        donor.getLastDonationDate(),
                        LocalDate.now()
                );

                if (days < 90) {
                    continue;
                }
            }

            eligibleDonors.add(donor);
        }

        return eligibleDonors;
    }

    // =====================================================
    // RANK DONORS
    // NO AUTOMATIC NOTIFICATION
    // =====================================================

    @Override
    @Transactional
    public List<DonorMatch> rankDonors(BloodRequest request) {

        if (request == null || request.getId() == null) {
            throw new IllegalArgumentException(
                    "Blood request is required for donor matching"
            );
        }

        List<Donor> eligibleDonors = findEligibleDonors(request);

        List<DonorMatch> matches = new ArrayList<>();

        for (Donor donor : eligibleDonors) {

            // Calculate actual distance
            Double distance = null;

            if (request.getHospital() != null) {

                distance = calculateDistanceKm(
                        donor.getLatitude(),
                        donor.getLongitude(),
                        request.getHospital().getLatitude(),
                        request.getHospital().getLongitude()
                );
            }

            double compatibilityScore = 35.0;

            double availabilityScore =
                    Boolean.TRUE.equals(donor.getAvailable())
                            ? 15.0
                            : 0.0;

            int successfulDonations =
                    donor.getSuccessfulDonations() == null
                            ? 0
                            : donor.getSuccessfulDonations();

            double donationHistoryScore =
                    ScoreCalculator.calculateDonationHistoryScore(
                            successfulDonations
                    );

            int accepted =
                    donor.getTotalRequestsAccepted() == null
                            ? 0
                            : donor.getTotalRequestsAccepted();

            int rejected =
                    donor.getTotalRequestsRejected() == null
                            ? 0
                            : donor.getTotalRequestsRejected();

            double reliabilityScore =
                    ScoreCalculator.calculateReliabilityScore(
                            accepted,
                            rejected
                    );

            double bloodLinkScore =
                    donor.getBloodLinkScore() == null
                            ? 0.0
                            : donor.getBloodLinkScore();

            double distanceForScoring =
                    distance == null ? Double.MAX_VALUE : distance;

            double finalScore =
                    ScoreCalculator.calculateScore(
                            distanceForScoring,
                            compatibilityScore,
                            availabilityScore,
                            donationHistoryScore,
                            reliabilityScore,
                            bloodLinkScore,
                            request.getPriority()
                    );

            // Reuse existing match to avoid duplicate records
            DonorMatch match =
                    donorMatchRepository
                            .findByDonor_User_IdAndBloodRequest_Id(
                                    donor.getUser().getId(),
                                    request.getId()
                            )
                            .orElseGet(DonorMatch::new);

            boolean isNewMatch = match.getId() == null;

            match.setBloodRequest(request);
            match.setDonor(donor);
            match.setDistanceKm(distance);
            match.setCompatibilityScore(compatibilityScore);
            match.setAvailabilityScore(availabilityScore);
            match.setDonationHistoryScore(donationHistoryScore);
            match.setReliabilityScore(reliabilityScore);
            match.setBloodLinkScore(bloodLinkScore);
            match.setFinalScore(finalScore);

            if (isNewMatch) {

                match.setNotificationSent(false);
                match.setAccepted(false);

                // IMPORTANT:
                // Ranked donor is not an actual applicant.
                match.setApplicationStatus(
                        DonorMatchStatus.NOT_APPLIED
                );

            } else if (match.getApplicationStatus() == null) {

                // Fix old records with a null application status.
                // Do not overwrite PENDING, ACCEPTED or REJECTED.
                match.setApplicationStatus(
                        DonorMatchStatus.NOT_APPLIED
                );
            }

            matches.add(match);
        }

        // =====================================================
        // SORTING
        // PRIMARY: NEAREST DISTANCE
        // SECONDARY: HIGHEST FINAL SCORE
        // =====================================================

        matches.sort(
                Comparator
                        .comparing(
                                DonorMatch::getDistanceKm,
                                Comparator.nullsLast(
                                        Comparator.naturalOrder()
                                )
                        )
                        .thenComparing(
                                DonorMatch::getFinalScore,
                                Comparator.nullsLast(
                                        Comparator.reverseOrder()
                                )
                        )
        );

        // =====================================================
        // SAVE MATCHES WITH RANK
        // =====================================================

        List<DonorMatch> savedMatches = new ArrayList<>();

        int rank = 1;

        for (DonorMatch match : matches) {

            match.setRank(rank++);

            DonorMatch savedMatch =
                    donorMatchRepository.save(match);

            savedMatches.add(savedMatch);
        }

        // No automatic notifications.
        // Hospital manually selects donors and sends invitations.

        return savedMatches;
    }

    // =====================================================
    // HAVERSINE DISTANCE CALCULATION
    // =====================================================

    private Double calculateDistanceKm(
            Number latitude1,
            Number longitude1,
            Number latitude2,
            Number longitude2) {

        if (latitude1 == null ||
                longitude1 == null ||
                latitude2 == null ||
                longitude2 == null) {

            return null;
        }

        double lat1 = latitude1.doubleValue();
        double lon1 = longitude1.doubleValue();
        double lat2 = latitude2.doubleValue();
        double lon2 = longitude2.doubleValue();

        if (!Double.isFinite(lat1) ||
                !Double.isFinite(lon1) ||
                !Double.isFinite(lat2) ||
                !Double.isFinite(lon2) ||
                Math.abs(lat1) > 90 ||
                Math.abs(lat2) > 90 ||
                Math.abs(lon1) > 180 ||
                Math.abs(lon2) > 180) {

            return null;
        }

        double earthRadiusKm = 6371.0;

        double latDistance = Math.toRadians(lat2 - lat1);
        double lonDistance = Math.toRadians(lon2 - lon1);

        double a =
                Math.sin(latDistance / 2) *
                        Math.sin(latDistance / 2) +
                        Math.cos(Math.toRadians(lat1)) *
                                Math.cos(Math.toRadians(lat2)) *
                                Math.sin(lonDistance / 2) *
                                Math.sin(lonDistance / 2);

        double c = 2 * Math.atan2(
                Math.sqrt(a),
                Math.sqrt(1 - a)
        );

        return earthRadiusKm * c;
    }
}
