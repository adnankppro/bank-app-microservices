package com.adnan.bankapp.profile.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Request to update user profile details")
public record UpdateProfileRequest(

        @Schema(description = "Updated address of the user", example = "Kochi, Kerala")
        String address
) {
}