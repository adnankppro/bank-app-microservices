package com.adnan.bankapp.authentication.controller;

import com.adnan.bankapp.authentication.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
@RequestMapping("/users")
@Tag(name = "User Management", description = "APIs for approving and rejecting users")
public class UserController {

    private final UserService userService;

    @PatchMapping("/approve/{id}")
    @Operation(summary = "Approve user",
            description = "Approves a registered user. Only ADMIN and SUPER_ADMIN can access this endpoint.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "User approved successfully"),
            @ApiResponse(responseCode = "403", description = "Access denied"),
            @ApiResponse(responseCode = "404", description = "User not found")
    })
    public ResponseEntity<Void> approve(
            @Parameter(description = "User ID", example = "101")
            @PathVariable Long id) {
        userService.approve(id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/reject/{id}")
    @Operation(summary = "Reject user",
            description = "Rejects a registered user. Only ADMIN and SUPER_ADMIN can access this endpoint.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "User rejected successfully"),
            @ApiResponse(responseCode = "403", description = "Access denied"),
            @ApiResponse(responseCode = "404", description = "User not found")
    })
    public ResponseEntity<Void> reject(
            @Parameter(description = "User ID", example = "101")
            @PathVariable Long id) {
        userService.reject(id);
        return ResponseEntity.noContent().build();
    }
}
