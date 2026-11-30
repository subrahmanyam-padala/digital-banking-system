package com.bankcore.beneficiary.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateBeneficiaryRequest(
        @NotBlank(message = "Nickname is required")
        @Size(min = 2, max = 80, message = "Nickname must be between 2 and 80 characters")
        String nickname
) {
}
