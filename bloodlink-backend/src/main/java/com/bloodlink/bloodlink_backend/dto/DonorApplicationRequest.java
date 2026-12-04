
package com.bloodlink.bloodlink_backend.dto;

import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class DonorApplicationRequest {

    @Size(max = 1000)
    private String message;

    private Boolean arrangementOffer = false;
}
