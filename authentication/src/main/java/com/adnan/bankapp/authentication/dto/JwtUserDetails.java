package com.adnan.bankapp.authentication.dto;

import com.adnan.bankapp.authentication.enums.Role;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "User information stored in JWT")
public record JwtUserDetails(

        @Schema(description = "User ID", example = "101")
        Long id,

        @Schema(description = "User email", example = "adnan@example.com")
        String email,

        @Schema(description = "User role", example = "USER")
        Role role
) {
}
