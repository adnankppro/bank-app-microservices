package com.adnan.bankapp.branch.dto;

import io.swagger.v3.oas.annotations.media.Schema; import jakarta.validation.constraints.NotBlank;

@Schema(description = "Request to create a new bank branch") public record CreateBranchRequest(

        @Schema(description = "Name of the branch", example = "Main Branch")
        @NotBlank
        String branchName,

        @Schema(description = "Unique branch code", example = "BR001")
        @NotBlank
        String branchCode,

        @Schema(description = "City of the branch", example = "Kochi")
        @NotBlank
        String city,

        @Schema(description = "State of the branch", example = "Kerala")
        @NotBlank
        String state,

        @Schema(description = "Complete branch address", example = "MG Road, Ernakulam, Kochi")
        @NotBlank
        String address,

        @Schema(description = "IFSC code of the branch", example = "BANK0001234")
        @NotBlank
        String ifscCode


) { }