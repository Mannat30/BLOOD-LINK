
package com.bloodlink.bloodlink_backend.dto;

import com.bloodlink.bloodlink_backend.Enum.BloodGroup;
import com.bloodlink.bloodlink_backend.Enum.DonorMatchStatus;
import com.bloodlink.bloodlink_backend.Enum.DonorMatchType;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Setter
public class AcceptedDonorResponse {

    private UUID matchId;

    private UUID donorId;

    private String donorName;

    private BloodGroup bloodGroup;

    private DonorMatchStatus applicationStatus;

    private DonorMatchType matchType;

    private LocalDateTime respondedAt;
}
