package com.adnan.bankapp.authentication.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Login token response")
public record LoginResponse(

        @Schema(description = "Token type", example = "Bearer")
        String type,

        @Schema(description = "Access token")
        String token
) {
}
