package com.bankapp.common.dto;

import com.bankapp.common.enums.UserStatus;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Response containing user profile information")
public record ProfileResponse(

        @Schema(description = "User ID", example = "1")
        Long id,

        @Schema(description = "User full name", example = "Adnan")
        String name,

        @Schema(description = "User email address", example = "adnan@example.com")
        String email,

        @Schema(description = "Branch code", example = "BR001")
        String branchCode,

        @Schema(description = "User account status", example = "ACTIVE")
        UserStatus status,

        @Schema(description = "User address")
        String address
) {
}