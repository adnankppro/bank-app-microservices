package com.adnan.bankapp.authentication.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Response containing a refreshed access token")
public record RefreshResponse(

        @Schema(description = "Token type", example = "Bearer")
        String type,

        @Schema(description = "New access token")
        String token
) {
}
