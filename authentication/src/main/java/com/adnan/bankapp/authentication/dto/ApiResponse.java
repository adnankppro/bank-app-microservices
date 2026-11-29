package com.adnan.bankapp.authentication.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;

@Schema(description = "Standard API response")
public record ApiResponse<T>(

        @Schema(description = "Indicates whether the request was successful", example = "true")
        boolean status,

        @Schema(description = "Response message", example = "Registered successfully")
        String message,

        @Schema(description = "Response data")
        T data,

        @Schema(description = "Response timestamp", example = "2026-11-29T10:30:00")
        LocalDateTime timestamp
) {
}
