package com.bankapp.common.dto;

import com.bankapp.common.enums.OtpPurpose; import io.swagger.v3.oas.annotations.media.Schema; import jakarta.validation.constraints.NotBlank; import jakarta.validation.constraints.NotNull;

@Schema(description = "Request to validate an OTP") public record OtpValidateRequest(

        @Schema(description = "Email address associated with the OTP", example = "user@example.com")
        @NotBlank
        String email,

        @Schema(description = "Purpose for which the OTP was generated", example = "REGISTER")
        @NotNull
        OtpPurpose otpPurpose,

        @Schema(description = "OTP received by the user", example = "123456")
        @NotBlank
        String otp


) { }