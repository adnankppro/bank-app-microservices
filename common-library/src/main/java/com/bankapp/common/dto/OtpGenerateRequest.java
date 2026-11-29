package com.bankapp.common.dto;

import com.bankapp.common.enums.OtpPurpose; import io.swagger.v3.oas.annotations.media.Schema; import jakarta.validation.constraints.NotBlank; import jakarta.validation.constraints.NotNull;

@Schema(description = "Request to generate an OTP for a specific purpose") public record OtpGenerateRequest(

        @Schema(description = "Email address where the OTP will be generated for", example = "user@example.com")
        @NotBlank
        String email,

        @Schema(description = "Purpose for generating the OTP", example = "REGISTER")
        @NotNull
        OtpPurpose otpPurpose


) { }