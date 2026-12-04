
package com.bloodlink.bloodlink_backend.dto;

import com.bloodlink.bloodlink_backend.Enum.BloodGroup;
import com.bloodlink.bloodlink_backend.Enum.DonorConfirmationStatus;
import com.bloodlink.bloodlink_backend.Enum.DonorMatchStatus;
import com.bloodlink.bloodlink_backend.Enum.DonorMatchType;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Setter
public class DonorApplicationResponse {

    private UUID matchId;
    private UUID requestId;
    private UUID donorId;
    private UUID notificationId;
    private String donorName;
    private BloodGroup bloodGroup;
    private String city;
    private String state;
    private Boolean available;

    private DonorMatchStatus applicationStatus;
    private DonorMatchType matchType;

    private Boolean arrangementOffer;
    private String donorMessage;

    private Boolean selectedByHospital;
    private DonorConfirmationStatus donorConfirmationStatus;

    private LocalDateTime createdAt;
}
