package com.adnan.bankapp.branch.controller;

import com.adnan.bankapp.branch.dto.BranchResponse; import com.adnan.bankapp.branch.dto.CreateBranchRequest; import com.adnan.bankapp.branch.service.BranchService; import io.swagger.v3.oas.annotations.Operation; import io.swagger.v3.oas.annotations.Parameter; import io.swagger.v3.oas.annotations.responses.ApiResponse; import io.swagger.v3.oas.annotations.responses.ApiResponses; import io.swagger.v3.oas.annotations.tags.Tag; import jakarta.validation.Valid; import lombok.RequiredArgsConstructor; import org.springframework.data.domain.Page; import org.springframework.data.domain.Pageable; import org.springframework.data.web.PageableDefault; import org.springframework.http.ResponseEntity; import org.springframework.security.access.prepost.PreAuthorize; import org.springframework.web.bind.annotation.*;

@RestController @RequiredArgsConstructor @RequestMapping("/branches") @Tag(name = "Branch Management", description = "APIs for managing and retrieving bank branches") public class BranchController {

    private final BranchService service;

    @PostMapping
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @Operation(summary = "Create a new branch",
            description = "Creates a new bank branch. Accessible only by super admins.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Branch created successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid branch details"),
            @ApiResponse(responseCode = "403", description = "Access denied"),
            @ApiResponse(responseCode = "409", description = "Branch code already exists")
    })
    public ResponseEntity<BranchResponse> create(
            @Valid @RequestBody CreateBranchRequest request) {
        return ResponseEntity.status(201).body(service.create(request));
    }

    @GetMapping
    @Operation(summary = "Get all branches",
            description = "Returns a paginated list of all available bank branches.")
    @ApiResponse(responseCode = "200", description = "Branches retrieved successfully")
    public ResponseEntity<Page<BranchResponse>> getAll(
            @PageableDefault Pageable pageable) {
        return ResponseEntity.ok(service.getAll(pageable));
    }

    @GetMapping("/{branchCode}")
    @Operation(summary = "Get branch by code",
            description = "Retrieves the details of a bank branch using its branch code.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Branch retrieved successfully"),
            @ApiResponse(responseCode = "404", description = "Branch not found")
    })
    public ResponseEntity<BranchResponse> getByBranchCode(
            @Parameter(description = "Unique branch code", example = "BR001")
            @PathVariable String branchCode) {
        return ResponseEntity.ok(service.getByBranchCode(branchCode));
    }

    @GetMapping("/exists/{branchCode}")
    @Operation(summary = "Check branch existence",
            description = "Checks whether a branch exists using its branch code. Mainly used by other services")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Branch existence checked successfully"),
            @ApiResponse(responseCode = "404", description = "Branch not found")
    })
    public void exists(
            @Parameter(description = "Branch code to verify", example = "BR001")
            @PathVariable String branchCode) {
        service.exists(branchCode);
    }


}