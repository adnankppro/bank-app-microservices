package com.bankapp.common.enums;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Application error codes")
public enum ErrorCode {

    // OTP
    OTP_GENERATE_LIMIT_EXCEEDED,
    OTP_VALIDATE_LIMIT_EXCEEDED,
    INVALID_OTP,

    // Auth
    EMAIL_ALREADY_EXISTS,
    INCORRECT_PASSWORD,
    UNAUTHORIZED_REQUEST,
    ID_NOT_FOUND,
    DATA_NOT_FOUND,
    INVALID_REFRESH_TOKEN,
    INVALID_ACCOUNT_STATUS,

    // Profile
    PROFILE_ALREADY_EXISTS,
    PROFILE_NOT_FOUND,

    // Service
    SERVICE_ERROR,
    INTERNAL_SERVER_ERROR,

    // Spring Boot / Java
    VALIDATION_ERROR,
    AUTHENTICATION_ERROR,
    ACCESS_DENIED,
    MALFORMED_JSON,
    METHOD_NOT_ALLOWED,

    // Branch
    BRANCH_NOT_FOUND,
    DUPLICATE_BRANCH_CODE,

    // Common
    INVALID_REQUEST
}
