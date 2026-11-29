package com.bankapp.common.dto;

import com.bankapp.common.enums.ErrorCode;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;
import java.util.List;

@Schema(description = "Standard error response returned by the application")
public record ErrorResponse(

        @Schema(description = "Error message", example = "Profile not found")
        String message,

        @Schema(description = "Application error code", example = "PROFILE_NOT_FOUND")
        ErrorCode errorCode,

        @Schema(description = "Time when the error occurred", example = "2026-11-29T10:30:00")
        LocalDateTime timestamp,

        @Schema(description = "HTTP status code", example = "404")
        int status,

        @Schema(description = "Request path", example = "/profiles/101")
        String path,

        @Schema(description = "Additional error details")
        List<String> details
) {
}
