package com.adnan.bankapp.authentication.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

@Schema(description = "Request to change the user's password")
public record PasswordChangeRequest(

        @NotBlank
        @Schema(description = "Current password", example = "OldPassword@123")
        String oldPassword,

        @NotBlank
        @Schema(description = "New password", example = "NewPassword@123")
        String newPassword,

        @NotBlank
        @Schema(description = "Confirmation of the new password", example = "NewPassword@123")
        String confirmPassword
) {
}
