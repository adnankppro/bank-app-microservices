package com.adnan.bankapp.otp.controller;

import com.adnan.bankapp.otp.service.OtpService; import com.bankapp.common.dto.OtpGenerateRequest; import com.bankapp.common.dto.OtpValidateRequest; import io.swagger.v3.oas.annotations.Operation; import io.swagger.v3.oas.annotations.responses.ApiResponse; import io.swagger.v3.oas.annotations.responses.ApiResponses; import io.swagger.v3.oas.annotations.tags.Tag; import jakarta.validation.Valid; import lombok.RequiredArgsConstructor; import lombok.extern.slf4j.Slf4j; import org.springframework.web.bind.annotation.PostMapping; import org.springframework.web.bind.annotation.RequestBody; import org.springframework.web.bind.annotation.RequestMapping; import org.springframework.web.bind.annotation.RestController;

@RestController @RequestMapping("/otp") @RequiredArgsConstructor @Slf4j @Tag(name = "OTP Management", description = "APIs for generating and validating OTPs") public class OtpController {

    private final OtpService otpService;

    @PostMapping("/generate")
    @Operation(summary = "Generate OTP",
            description = "Generates an OTP for the provided email address and purpose. The generated OTP is processed through the notification flow. This endpoint is not for direct access.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "OTP generated successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid request details"),
            @ApiResponse(responseCode = "429", description = "OTP generation limit exceeded")
    })
    public void generate(@Valid @RequestBody OtpGenerateRequest request) {
        otpService.generate(request);
    }

    @PostMapping("/validate")
    @Operation(summary = "Validate OTP",
            description = "Validates the OTP provided for the specified email address and purpose. This endpoint is not for direct access.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "OTP validated successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid or expired OTP"),
            @ApiResponse(responseCode = "429", description = "OTP validation limit exceeded")
    })
    public void validate(@Valid @RequestBody OtpValidateRequest request) {
        otpService.validate(request);
    }


}