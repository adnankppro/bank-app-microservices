package com.adnan.bankapp.authentication.controller;

import com.adnan.bankapp.authentication.dto.*;
import com.adnan.bankapp.authentication.service.AuthenticationService;
import com.bankapp.common.dto.MyDetails;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Authentication", description = "APIs for user registration, login and account security")
public class AuthenticationController {

    private final AuthenticationService service;

    @PostMapping("/register")
    @Operation(summary = "Register new account",
            description = "Registers a new user and initiates the registration OTP process.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Registration initiated successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid request"),
            @ApiResponse(responseCode = "409", description = "Email already used")
    })
    public ResponseEntity<com.adnan.bankapp.authentication.dto.ApiResponse<String>> register(
            @Valid @RequestBody RegisterRequest request) {
        service.register(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new com.adnan.bankapp.authentication.dto.ApiResponse<>(true, "Registered successfully", "ok", LocalDateTime.now()));
    }

    @PostMapping("/register/verify")
    @Operation(summary = "Verify registration OTP",
            description = "Verifies the OTP submitted during user registration.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Registration verified successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid or expired OTP")
    })
    public ResponseEntity<Void> verifyRegister(
            @Valid @RequestBody VerifyRegisterRequest request) {
        service.verifyRegister(request);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/password/setup")
    @Operation(summary = "Generate password setup OTP",
            description = "Initiates the password setup process by generating an OTP.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Password setup OTP request processed"),
            @ApiResponse(responseCode = "400", description = "Invalid request")
    })
    public ResponseEntity<Void> setupPassword(
            @Valid @RequestBody PasswordSetupRequest request) {
        service.generatePasswordOtp(request);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/password/setup/verify")
    @Operation(summary = "Verify OTP and set password",
            description = "Verifies the password setup OTP and sets the user's password.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Password set successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid request or OTP")
    })
    public ResponseEntity<Void> verifyPasswordSetup(
            @Valid @RequestBody VerifyPasswordSetupRequest request) {
        service.setPassword(request);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/login")
    @Operation(summary = "User login",
            description = "Authenticates the user and returns an access token.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Login successful"),
            @ApiResponse(responseCode = "401", description = "Invalid credentials"),
            @ApiResponse(responseCode = "400", description = "Invalid request")
    })
    public ResponseEntity<RefreshResponse> login(
            @Valid @RequestBody LoginRequest request,
            HttpServletResponse response) {
        return ResponseEntity.ok(service.login(request, response));
    }

    @PostMapping("/refresh")
    @Operation(summary = "Refresh access token",
            description = "Uses the refresh token cookie to generate a new access token.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Token refreshed successfully"),
            @ApiResponse(responseCode = "401", description = "Invalid or expired refresh token")
    })
    public ResponseEntity<RefreshResponse> refresh(
            @Parameter(description = "Refresh token stored in the cookie", hidden = true)
            @CookieValue(value = "refreshToken", required = false) String refreshToken) {
        return ResponseEntity.ok(service.refresh(refreshToken));
    }

    @PostMapping("/password/change")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Change password",
            description = "Allows an authenticated user to change their password.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Password changed successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid password details"),
            @ApiResponse(responseCode = "401", description = "User is not authenticated")
    })
    public ResponseEntity<Void> changePassword(
            @Parameter(hidden = true)
            @AuthenticationPrincipal MyDetails myDetails,
            @Valid @RequestBody PasswordChangeRequest request) {
        service.changePassword(request, myDetails.id());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/logout")
    @Operation(summary = "User logout",
            description = "Logs out the user and clears the refresh token.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Logout successful")
    })
    public ResponseEntity<Void> logout(
            @Parameter(description = "Refresh token stored in the cookie", hidden = true)
            @CookieValue(value = "refreshToken", required = false) String cookieToken,
            HttpServletResponse response) {
        service.logout(cookieToken, response);
        return ResponseEntity.noContent().build();
    }
}
