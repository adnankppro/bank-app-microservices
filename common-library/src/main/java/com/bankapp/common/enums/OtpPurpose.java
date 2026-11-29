package com.bankapp.common.enums;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Purpose for which an OTP is generated")
public enum OtpPurpose {
    REGISTER,
    GENERATE_PASSWORD,
    CHANGE_PASSWORD,
    SET_PIN
}
