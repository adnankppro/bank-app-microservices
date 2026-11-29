package com.bankapp.common.dto;

import com.bankapp.common.enums.UserStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

@Schema(description = "Request to create a user profile")
public record CreateProfileRequest(

        @NotNull
        @Min(1)
        @Schema(description = "User ID", example = "101")
        Long id,

        @NotBlank
        @Schema(description = "Full name of the user", example = "Adnan")
        String name,

        @NotBlank
        @Schema(description = "User email address", example = "adnan@example.com")
        String email,

        @NotBlank
        @Schema(description = "User residential address", example = "Kochi, Kerala")
        String address,

        @NotNull
        @Schema(description = "Date of birth", example = "2004-05-15")
        LocalDate dateOfBirth,

        @NotNull
        @Schema(description = "Branch code", example = "BR001")
        String branchCode,

        @NotNull
        @Schema(description = "Current user status", example = "PENDING_ADMIN_VERIFICATION")
        UserStatus status
) {
}
