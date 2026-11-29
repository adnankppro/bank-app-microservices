package com.adnan.bankapp.authentication.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

@Schema(description = "Request for user login")
public record LoginRequest(

        @NotBlank
        @Email
        @Schema(description = "Registered email address", example = "adnan@example.com")
        String email,

        @NotBlank
        @Schema(description = "User password", example = "Password@123")
        String password
) {
}
