package com.adnan.bankapp.profile.controller;

import com.adnan.bankapp.profile.dto.ProfileFilter;
import com.adnan.bankapp.profile.dto.UpdateProfileRequest;
import com.adnan.bankapp.profile.service.ProfileService;
import com.bankapp.common.dto.CreateProfileRequest;
import com.bankapp.common.dto.MyDetails;
import com.bankapp.common.dto.ProfileResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/profiles")
@Tag(name = "User Profile", description = "APIs for managing user profiles")
public class ProfileController {

    private final ProfileService service;

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
    @Operation(
            summary = "Create a user profile",
            description = "Internal API called by the Authentication Service during user registration."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Profile created successfully",
                    content = @Content(schema = @Schema(implementation = ProfileResponse.class))),
            @ApiResponse(responseCode = "400", description = "Invalid request data"),
            @ApiResponse(responseCode = "403", description = "Access denied"),
            @ApiResponse(responseCode = "409", description = "Profile already exists")
    })
    public ResponseEntity<ProfileResponse> create(
            @Valid @RequestBody CreateProfileRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED.value()).body(service.create(request));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
    @Operation(
            summary = "Get profile by ID",
            description = "Retrieves a user profile using its ID. Only ADMIN and SUPER_ADMIN can access this endpoint."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Profile retrieved successfully",
                    content = @Content(schema = @Schema(implementation = ProfileResponse.class))),
            @ApiResponse(responseCode = "403", description = "Access denied"),
            @ApiResponse(responseCode = "404", description = "Profile not found")
    })
    public ResponseEntity<ProfileResponse> getById(
            @Parameter(description = "User profile ID", example = "101")
            @PathVariable Long id) {
        return ResponseEntity.ok(service.getById(id));
    }

    @GetMapping("/{id}/name")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
    @Operation(
            summary = "Get profile name by ID",
            description = "Retrieves only the name of a user using their profile ID."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Name retrieved successfully"),
            @ApiResponse(responseCode = "403", description = "Access denied"),
            @ApiResponse(responseCode = "404", description = "Profile not found")
    })
    public ResponseEntity<String> getNameById(
            @Parameter(description = "User profile ID", example = "101")
            @PathVariable Long id) {
        return ResponseEntity.ok(service.getNameById(id));
    }

    // get details (self)
    @GetMapping("/me")
    @PreAuthorize("isAuthenticated()")
    @Operation(
            summary = "Get my profile",
            description = "Retrieves the profile of the currently authenticated user."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Profile retrieved successfully",
                    content = @Content(schema = @Schema(implementation = ProfileResponse.class))),
            @ApiResponse(responseCode = "401", description = "User is not authenticated")
    })
    public ResponseEntity<ProfileResponse> getMyProfile(
            @Parameter(hidden = true)
            @AuthenticationPrincipal MyDetails myDetails) {
        return ResponseEntity.ok(service.getById(myDetails.id()));
    }

    //update self
    @PatchMapping("/me")
    @PreAuthorize("isAuthenticated()")
    @Operation(
            summary = "Update my profile",
            description = "Updates the profile of the currently authenticated user."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Profile updated successfully",
                    content = @Content(schema = @Schema(implementation = ProfileResponse.class))),
            @ApiResponse(responseCode = "401", description = "User is not authenticated"),
            @ApiResponse(responseCode = "404", description = "Profile not found")
    })
    public ResponseEntity<ProfileResponse> update(
            @Parameter(hidden = true)
            @AuthenticationPrincipal MyDetails myDetails,
            @RequestBody UpdateProfileRequest request) {
        return ResponseEntity.ok(service.update(myDetails.id(), request));
    }

    // get all (specification) create ProfileResponseFilter
    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
    @Operation(
            summary = "Get all profiles",
            description = "Retrieves profiles with pagination and optional filtering. Only ADMIN and SUPER_ADMIN can access this endpoint."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Profiles retrieved successfully"),
            @ApiResponse(responseCode = "403", description = "Access denied")
    })
    public ResponseEntity<Page<ProfileResponse>> getAll(
            @ParameterObject @PageableDefault Pageable pageable,
            @ParameterObject @ModelAttribute ProfileFilter filter) {
        return ResponseEntity.ok(service.getAll(pageable, filter));
    }
}
