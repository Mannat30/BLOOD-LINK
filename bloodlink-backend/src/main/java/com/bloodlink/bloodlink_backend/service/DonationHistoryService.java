package com.bloodlink.bloodlink_backend.service;

import com.bloodlink.bloodlink_backend.dto.DonationHistoryRequest;
import com.bloodlink.bloodlink_backend.dto.DonationHistoryResponse;
import com.bloodlink.bloodlink_backend.entity.User;

import java.util.List;
import java.util.UUID;

public interface DonationHistoryService {

    DonationHistoryResponse donate(UUID notificationId, DonationHistoryRequest request, User requester);

    List<DonationHistoryResponse> getAllDonations(User requester);

    DonationHistoryResponse getDonation(UUID donationId, User requester);

}