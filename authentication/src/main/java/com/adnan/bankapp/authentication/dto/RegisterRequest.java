package com.adnan.bankapp.authentication.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

@Schema(description = "Request to register a new user")
public record RegisterRequest(

        @NotBlank
        @Schema(description = "Full name of the user", example = "Adnan")
        String name,

        @NotBlank
        @Email
        @Schema(description = "Email address", example = "adnan@example.com")
        String email,

        @NotBlank
        @Schema(description = "Residential address", example = "Kochi, Kerala")
        String address,

        @NotNull
        @Schema(description = "Date of birth", example = "2004-05-15")
        LocalDate dateOfBirth,

        @NotNull
        @Schema(description = "Branch code", example = "BR001")
        String branchCode
) {
}
