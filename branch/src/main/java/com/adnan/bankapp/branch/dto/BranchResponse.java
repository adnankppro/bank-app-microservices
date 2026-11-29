package com.adnan.bankapp.branch.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Contains the details of a bank branch") public record BranchResponse(

        @Schema(description = "Name of the bank branch", example = "Main Branch")
        String branchName,

        @Schema(description = "Unique branch code", example = "BR001")
        String branchCode,

        @Schema(description = "City where the branch is located", example = "Kochi")
        String city,

        @Schema(description = "State where the branch is located", example = "Kerala")
        String state,

        @Schema(description = "Complete address of the branch", example = "MG Road, Ernakulam, Kochi")
        String address,

        @Schema(description = "IFSC code of the branch", example = "BANK0001234")
        String ifscCode


) { }