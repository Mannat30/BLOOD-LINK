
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

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MatchingServiceRealtimeTest {

    @Mock
    private DonorRepo donorRepo;

    @Mock
    private DonorMatchRepository donorMatchRepository;

    @Mock
    private RealtimeNotificationService realtimeNotificationService;

    @InjectMocks
    private MatchingServiceImp matchingService;

    private BloodRequest request;
    private Hospital hospital;

    @BeforeEach
    void setUp() {

        hospital = new Hospital();

        hospital.setLatitude(26.9124);
        hospital.setLongitude(75.7873);
        hospital.setHospitalName("City Hospital");
        hospital.setCity("Jaipur");

        request = new BloodRequest();

        request.setId(UUID.randomUUID());
        request.setHospital(hospital);
        request.setBloodGroup(BloodGroup.O_NEGATIVE);
        request.setPriority(RequestPriority.CRITICAL);
        request.setUnitsRequired(2);
    }

    // Helper method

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
        donor.setSuccessfulDonations(5);
        donor.setTotalRequestsAccepted(5);
        donor.setTotalRequestsRejected(0);
        donor.setBloodLinkScore(80.0);
        donor.setLastDonationDate(null);

        return donor;
    }

    private void mockMatchSaving() {

        when(donorMatchRepository.save(any(DonorMatch.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }

    // TEST 1: Critical request should rank eligible donors

    @Test
    void shouldRankEligibleDonorForCriticalRequest() {

        Donor donor = createDonor(
                BloodGroup.O_NEGATIVE,
                26.9130,
                75.7880
        );

        when(donorRepo.findByAvailableTrue())
                .thenReturn(List.of(donor));

        mockMatchSaving();

        List<DonorMatch> result =
                matchingService.rankDonors(request);

        assertEquals(1, result.size());

        assertEquals(donor, result.get(0).getDonor());
        assertEquals(request, result.get(0).getBloodRequest());
        assertEquals(1, result.get(0).getRank());

        verify(donorMatchRepository, times(1))
                .save(any(DonorMatch.class));

        verifyNoInteractions(realtimeNotificationService);
    }

    // TEST 2: Multiple eligible donors should all be ranked

    @Test
    void shouldRankAllEligibleDonorsWithoutAutomaticAlerts() {

        Donor donor1 = createDonor(
                BloodGroup.O_NEGATIVE,
                26.9130,
                75.7880
        );

        Donor donor2 = createDonor(
                BloodGroup.O_NEGATIVE,
                26.9140,
                75.7890
        );

        when(donorRepo.findByAvailableTrue())
                .thenReturn(List.of(donor1, donor2));

        mockMatchSaving();

        List<DonorMatch> result =
                matchingService.rankDonors(request);

        assertEquals(2, result.size());

        assertNotNull(result.get(0).getRank());
        assertNotNull(result.get(1).getRank());

        assertEquals(1, result.get(0).getRank());
        assertEquals(2, result.get(1).getRank());

        verify(donorMatchRepository, times(2))
                .save(any(DonorMatch.class));

        verifyNoInteractions(realtimeNotificationService);
    }

    // TEST 3: Normal request should also avoid automatic alerts

    @Test
    void shouldNotSendRealtimeAlertForNormalRequest() {

        request.setPriority(RequestPriority.HIGH);

        Donor donor = createDonor(
                BloodGroup.O_NEGATIVE,
                26.9130,
                75.7880
        );

        when(donorRepo.findByAvailableTrue())
                .thenReturn(List.of(donor));

        mockMatchSaving();

        List<DonorMatch> result =
                matchingService.rankDonors(request);

        assertEquals(1, result.size());

        verify(donorMatchRepository)
                .save(any(DonorMatch.class));

        verifyNoInteractions(realtimeNotificationService);
    }

    // TEST 4: Matching should calculate donor distance

    @Test
    void shouldCalculateDistanceForEligibleDonor() {

        Donor donor = createDonor(
                BloodGroup.O_NEGATIVE,
                26.9130,
                75.7880
        );

        when(donorRepo.findByAvailableTrue())
                .thenReturn(List.of(donor));

        mockMatchSaving();

        List<DonorMatch> result =
                matchingService.rankDonors(request);

        assertEquals(1, result.size());

        assertNotNull(result.get(0).getDistanceKm());

        assertTrue(result.get(0).getDistanceKm() >= 0);

        assertEquals(donor, result.get(0).getDonor());
        assertEquals(request, result.get(0).getBloodRequest());

        verifyNoInteractions(realtimeNotificationService);
    }
}
