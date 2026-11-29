package com.adnan.bankapp.authentication.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

@Schema(description = "Request to initiate password setup")
public record PasswordSetupRequest(

        @NotBlank
        @Email
        @Schema(description = "Registered email address", example = "adnan@example.com")
        String email
) {
}
