
package com.bloodlink.bloodlink_backend.service;

import com.bloodlink.bloodlink_backend.Enum.BloodGroup;
import com.bloodlink.bloodlink_backend.Enum.RequestPriority;
import com.bloodlink.bloodlink_backend.entity.BloodRequest;
import com.bloodlink.bloodlink_backend.entity.Donor;
import com.bloodlink.bloodlink_backend.entity.DonorMatch;
import com.bloodlink.bloodlink_backend.entity.Hospital;
import com.bloodlink.bloodlink_backend.entity.User;
import com.bloodlink.bloodlink_backend.repo.DonorMatchRepository;
import com.bloodlink.bloodlink_backend.repo.DonorRepo;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MatchingServiceImpTest {

    @Mock
    private DonorRepo donorRepo;

    @Mock
    private DonorMatchRepository donorMatchRepository;

    @InjectMocks
    private MatchingServiceImp matchingService;

    private BloodRequest request;
    private Hospital hospital;

    @BeforeEach
    void setUp() {

        hospital = new Hospital();

        hospital.setLatitude(26.9124);
        hospital.setLongitude(75.7873);

        request = new BloodRequest();

        request.setId(UUID.randomUUID());
        request.setHospital(hospital);
        request.setBloodGroup(BloodGroup.A_POSITIVE);
        request.setPriority(RequestPriority.HIGH);
    }

    // Helper method to create a valid donor for matching

    private Donor createDonor(
            BloodGroup bloodGroup,
            double latitude,
            double longitude) {

        User user = new User();
        user.setId(UUID.randomUUID());

        Donor donor = new Donor();

        donor.setId(UUID.randomUUID());
        donor.setUser(user);

        donor.setBloodGroup(bloodGroup);
        donor.setLatitude(latitude);
        donor.setLongitude(longitude);

        donor.setAvailable(true);
        donor.setLastDonationDate(null);

        donor.setSuccessfulDonations(0);
        donor.setTotalRequestsAccepted(0);
        donor.setTotalRequestsRejected(0);
        donor.setBloodLinkScore(0.0);

        return donor;
    }

    // TEST 1: Eligible donor

    @Test
    void shouldReturnEligibleDonor() {

        Donor donor = createDonor(
                BloodGroup.A_POSITIVE,
                26.9130,
                75.7880
        );

        when(donorRepo.findByAvailableTrue())
                .thenReturn(List.of(donor));

        List<Donor> result =
                matchingService.findEligibleDonors(request);

        assertEquals(1, result.size());
        assertEquals(donor, result.get(0));

        verify(donorRepo).findByAvailableTrue();
    }

    // TEST 2: Reject donor who donated within 90 days

    @Test
    void shouldRejectDonorWhoDonatedWithin90Days() {

        Donor donor = createDonor(
                BloodGroup.A_POSITIVE,
                26.9130,
                75.7880
        );

        donor.setLastDonationDate(
                LocalDate.now().minusDays(30)
        );

        when(donorRepo.findByAvailableTrue())
                .thenReturn(List.of(donor));

        List<Donor> result =
                matchingService.findEligibleDonors(request);

        assertTrue(result.isEmpty());
    }

    // TEST 3: Donor with no previous donation

    @Test
    void shouldAllowDonorWithNoPreviousDonation() {

        Donor donor = createDonor(
                BloodGroup.A_POSITIVE,
                26.9130,
                75.7880
        );

        donor.setLastDonationDate(null);

        when(donorRepo.findByAvailableTrue())
                .thenReturn(List.of(donor));

        List<Donor> result =
                matchingService.findEligibleDonors(request);

        assertEquals(1, result.size());
        assertEquals(donor, result.get(0));
    }

    // TEST 4: Reject incompatible blood group

    @Test
    void shouldRejectIncompatibleBloodGroup() {

        Donor donor = createDonor(
                BloodGroup.B_POSITIVE,
                26.9130,
                75.7880
        );

        when(donorRepo.findByAvailableTrue())
                .thenReturn(List.of(donor));

        List<Donor> result =
                matchingService.findEligibleDonors(request);

        assertTrue(result.isEmpty());
    }

    // TEST 5: Return only eligible donors

    @Test
    void shouldReturnOnlyEligibleDonors() {

        Donor eligibleDonor = createDonor(
                BloodGroup.A_POSITIVE,
                26.9130,
                75.7880
        );

        Donor recentDonor = createDonor(
                BloodGroup.A_POSITIVE,
                26.9140,
                75.7890
        );

        recentDonor.setLastDonationDate(
                LocalDate.now().minusDays(20)
        );

        Donor incompatibleDonor = createDonor(
                BloodGroup.B_POSITIVE,
                26.9150,
                75.7900
        );

        when(donorRepo.findByAvailableTrue())
                .thenReturn(List.of(
                        eligibleDonor,
                        recentDonor,
                        incompatibleDonor
                ));

        List<Donor> result =
                matchingService.findEligibleDonors(request);

        assertEquals(1, result.size());
        assertEquals(eligibleDonor, result.get(0));
    }

    // TEST 6: No available donors

    @Test
    void shouldReturnEmptyWhenNoAvailableDonors() {

        when(donorRepo.findByAvailableTrue())
                .thenReturn(List.of());

        List<Donor> result =
                matchingService.findEligibleDonors(request);

        assertTrue(result.isEmpty());
    }

    // TEST 7: Available donors repository is used

    @Test
    void shouldFetchAvailableDonorsFromRepository() {

        when(donorRepo.findByAvailableTrue())
                .thenReturn(List.of());

        matchingService.findEligibleDonors(request);

        verify(donorRepo, times(1))
                .findByAvailableTrue();
    }

    // TEST 8: Critical priority still finds eligible donors

    @Test
    void shouldFindEligibleDonorsForCriticalPriority() {

        request.setPriority(RequestPriority.CRITICAL);

        Donor donor = createDonor(
                BloodGroup.A_POSITIVE,
                26.9130,
                75.7880
        );

        when(donorRepo.findByAvailableTrue())
                .thenReturn(List.of(donor));

        List<Donor> result =
                matchingService.findEligibleDonors(request);

        assertEquals(1, result.size());
    }

    // TEST 9: Null priority still finds eligible donors

    @Test
    void shouldFindEligibleDonorsWhenPriorityIsNull() {

        request.setPriority(null);

        Donor donor = createDonor(
                BloodGroup.A_POSITIVE,
                26.9130,
                75.7880
        );

        when(donorRepo.findByAvailableTrue())
                .thenReturn(List.of(donor));

        List<Donor> result =
                matchingService.findEligibleDonors(request);

        assertEquals(1, result.size());
    }

    // TEST 10: Rank donors by distance and score

    @Test
    void shouldRankHigherScoringDonorFirstWhenDistancesAreEqual() {

        Donor donor1 = createDonor(
                BloodGroup.A_POSITIVE,
                26.9130,
                75.7880
        );

        Donor donor2 = createDonor(
                BloodGroup.A_POSITIVE,
                26.9130,
                75.7880
        );

        donor1.setSuccessfulDonations(10);
        donor1.setTotalRequestsAccepted(10);
        donor1.setTotalRequestsRejected(0);
        donor1.setBloodLinkScore(90.0);

        donor2.setSuccessfulDonations(1);
        donor2.setTotalRequestsAccepted(1);
        donor2.setTotalRequestsRejected(5);
        donor2.setBloodLinkScore(20.0);

        when(donorRepo.findByAvailableTrue())
                .thenReturn(List.of(donor1, donor2));

        when(donorMatchRepository.save(any(DonorMatch.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        List<DonorMatch> result =
                matchingService.rankDonors(request);

        assertEquals(2, result.size());

        assertTrue(
                result.get(0).getFinalScore()
                        >= result.get(1).getFinalScore()
        );

        assertEquals(1, result.get(0).getRank());
        assertEquals(2, result.get(1).getRank());

        verify(donorMatchRepository, times(2))
                .save(any(DonorMatch.class));
    }

    // TEST 11: All eligible donors are ranked
    // Current production service does not impose a 10-donor limit.

    @Test
    void shouldRankAllEligibleDonors() {

        List<Donor> donors = new ArrayList<>();

        for (int i = 0; i < 15; i++) {

            Donor donor = createDonor(
                    BloodGroup.A_POSITIVE,
                    26.9124 + (i * 0.001),
                    75.7873 + (i * 0.001)
            );

            donor.setSuccessfulDonations(i);
            donor.setTotalRequestsAccepted(i);
            donor.setTotalRequestsRejected(0);
            donor.setBloodLinkScore((double) i);

            donors.add(donor);
        }

        when(donorRepo.findByAvailableTrue())
                .thenReturn(donors);

        when(donorMatchRepository.save(any(DonorMatch.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        List<DonorMatch> result =
                matchingService.rankDonors(request);

        assertEquals(15, result.size());

        assertEquals(1, result.get(0).getRank());
        assertEquals(15, result.get(14).getRank());

        verify(donorMatchRepository, times(15))
                .save(any(DonorMatch.class));
    }

    // TEST 12: Empty ranking when no eligible donors

    @Test
    void shouldReturnEmptyRankingWhenNoEligibleDonors() {

        when(donorRepo.findByAvailableTrue())
                .thenReturn(List.of());

        List<DonorMatch> result =
                matchingService.rankDonors(request);

        assertTrue(result.isEmpty());

        verify(donorMatchRepository, never())
                .save(any(DonorMatch.class));
    }

    // TEST 13: Request is required for ranking

    @Test
    void shouldRejectNullRequestForRanking() {

        assertThrows(
                IllegalArgumentException.class,
                () -> matchingService.rankDonors(null)
        );
    }
}
