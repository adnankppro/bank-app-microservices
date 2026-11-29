package com.adnan.bankapp.banking.account.dto;

import io.swagger.v3.oas.annotations.media.Schema; import jakarta.validation.constraints.NotBlank; import jakarta.validation.constraints.Pattern;

@Schema(description = "Request to change an existing account PIN") public record ChangePinRequest(

        @Schema(description = "10-digit bank account number", example = "1234567890")
        @NotBlank(message = "Account number must not be null")
        @Pattern(regexp = "^\\d{10}$", message = "Account number must be exactly 10 digits")
        String accountNumber,

        @Schema(description = "Current 4-digit PIN", example = "1234")
        @NotBlank(message = "New PIN must not be null")
        @Pattern(regexp = "^\\d{4}$", message = "PIN must be exactly 4 digits")
        String oldPin,

        @Schema(description = "New 4-digit PIN", example = "5678")
        @NotBlank(message = "New PIN must not be null")
        @Pattern(regexp = "^\\d{4}$", message = "PIN must be exactly 4 digits")
        String newPin,

        @Schema(description = "Confirmation of the new PIN", example = "5678")
        @NotBlank(message = "Confirm PIN must not be null")
        @Pattern(regexp = "^\\d{4}$", message = "PIN must be exactly 4 digits")
        String confirmPin


) { }