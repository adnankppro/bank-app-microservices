package com.adnan.bankapp.authentication.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Response after administrator registration")
public record RegisterResponse(

        @Schema(description = "Registered email address", example = "admin@example.com")
        String email,

        @Schema(description = "Registration message", example = "Administrator created successfully")
        String message
) {
}
