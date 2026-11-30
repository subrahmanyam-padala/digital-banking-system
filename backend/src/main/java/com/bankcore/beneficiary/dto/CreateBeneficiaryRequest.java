package com.bankcore.beneficiary.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateBeneficiaryRequest(
        @NotBlank(message = "Destination account number is required")
        @Size(min = 6, max = 20, message = "Destination account number must be between 6 and 20 characters")
        String destinationAccountNumber,

        @NotBlank(message = "Nickname is required")
        @Size(min = 2, max = 80, message = "Nickname must be between 2 and 80 characters")
        String nickname
) {
}
