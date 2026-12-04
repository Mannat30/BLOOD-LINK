
package com.bloodlink.bloodlink_backend.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Getter
@Setter
@AllArgsConstructor
public class HospitalResponse {

    private UUID id;
    private UUID userId;
    private String hospitalName;
    private String city;
    private Boolean verified;
}
