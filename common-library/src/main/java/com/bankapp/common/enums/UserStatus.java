package com.bankapp.common.enums;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Possible statuses of a user account")
public enum UserStatus {
    ACTIVE,
    PENDING_ADMIN_VERIFICATION,
    PENDING_PASSWORD_GENERATION,
    BLOCKED,
    CLOSED,
    REJECTED
}
