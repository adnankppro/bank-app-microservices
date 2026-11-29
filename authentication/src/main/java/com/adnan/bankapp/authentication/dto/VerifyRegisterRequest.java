package com.adnan.bankapp.authentication.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

@Schema(description = "Request to verify registration OTP")
public record VerifyRegisterRequest(

        @NotBlank
        @Email
        @Schema(description = "Registered email address", example = "adnan@example.com")
        String email,

        @NotBlank
        @Schema(description = "OTP received by the user", example = "123456")
        String otp
) {
}
