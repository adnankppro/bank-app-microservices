package com.adnan.bankapp.authentication.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Request to verify OTP and set a password")
public record VerifyPasswordSetupRequest(

        @NotBlank
        @Email
        @Schema(description = "Registered email address", example = "adnan@example.com")
        String email,

        @NotBlank
        @Size(min = 8)
        @Schema(description = "New password with at least 8 characters", example = "Password@123")
        String password,

        @NotBlank
        @Size(min = 8)
        @Schema(description = "Confirm the new password", example = "Password@123")
        String confirmPassword,

        @NotBlank
        @Schema(description = "OTP received by the user", example = "123456")
        String otp
) {
}
