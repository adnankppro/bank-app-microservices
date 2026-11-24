package com.bankapp.common.feign;

import com.bankapp.common.exception.*;
import com.bankapp.common.dto.ErrorResponse;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import feign.Response;
import feign.codec.ErrorDecoder;

import java.io.IOException;
import java.io.InputStream;

public class CustomErrorDecoder implements ErrorDecoder {

    private static final ObjectMapper MAPPER = new ObjectMapper()
            .findAndRegisterModules()
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false)
            .configure(DeserializationFeature.READ_UNKNOWN_ENUM_VALUES_AS_NULL, true);

    private final ErrorDecoder defaultDecoder = new ErrorDecoder.Default();

    @Override
    public Exception decode(String methodKey, Response response) {
        byte[] body = readBody(response);
        Response copy = response.toBuilder().body(body).build();

        Exception business = toBusinessException(parse(body));
        return business != null ? business : defaultDecoder.decode(methodKey, copy);
    }

    private Exception toBusinessException(ErrorResponse error) {
        if (error == null || error.errorCode() == null) return null;
        String message = error.message() != null ? error.message() : "Service error";

        return switch (error.errorCode()) {
            case INVALID_OTP -> new InvalidOtpException(message);
            case EMAIL_ALREADY_EXISTS -> new EmailAlreadyExistsException(message);
            case OTP_GENERATE_LIMIT_EXCEEDED -> new OtpGenerateLimitExceededException(message);
            case OTP_VALIDATE_LIMIT_EXCEEDED -> new OtpValidateLimitExceededException(message);
            case BRANCH_NOT_FOUND -> new BranchNotFoundException(message);
            case PROFILE_ALREADY_EXISTS -> new ProfileAlreadyExistsException(message);
            default -> null;
        };
    }

    private byte[] readBody(Response response) {
        if (response.body() == null) return new byte[0];
        try (InputStream in = response.body().asInputStream()) {
            return in.readAllBytes();
        } catch (IOException e) {
            return new byte[0];
        }
    }

    private ErrorResponse parse(byte[] body) {
        if (body.length == 0) return null;
        try {
            return MAPPER.readValue(body, ErrorResponse.class);
        } catch (IOException e) {
            return null;
        }
    }
}
