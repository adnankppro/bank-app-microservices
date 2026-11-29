package com.adnan.bankapp.profile.dto;

import com.bankapp.common.enums.UserStatus;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Filters used when searching user profiles")
public record ProfileFilter(

        @Schema(description = "Filter by email address", example = "user@example.com")
        String email,

        @Schema(description = "Filter by branch code", example = "BR001")
        String branch,

        @Schema(description = "Filter by address", example = "Chennai")
        String address,

        @Schema(description = "Filter by user name", example = "Adnan")
        String name,

        @Schema(description = "Filter by user account status", example = "ACTIVE")
        UserStatus status
) {
}
