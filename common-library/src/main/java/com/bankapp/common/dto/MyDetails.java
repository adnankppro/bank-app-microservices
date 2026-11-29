package com.bankapp.common.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Authenticated user details")
public record MyDetails(

        @Schema(description = "User email address", example = "adnan@example.com")
        String email,

        @Schema(description = "User ID", example = "101")
        Long id
) {
}
