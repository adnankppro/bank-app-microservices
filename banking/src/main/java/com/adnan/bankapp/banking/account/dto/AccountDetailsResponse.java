package com.adnan.bankapp.banking.account.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;

@Schema(description = "Contains the details of a bank account") public record AccountDetailsResponse(

        @Schema(description = "Unique 10-digit bank account number", example = "1234567890")
        String accountNumber,

        @Schema(description = "Branch code associated with the account", example = "BR001")
        String branchCode,

        @Schema(description = "ID of the account holder", example = "101")
        Long userId,

        @Schema(description = "Current account balance", example = "25000.00")
        BigDecimal balance


) { }