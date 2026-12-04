
package com.bloodlink.bloodlink_backend.dto;

public record ContactSharingResponse(
        boolean donorConsent,
        boolean requesterConsent,
        boolean mutualConsent,
        String donorPhone,
        String requesterPhone
) {}
