package com.adnan.bankapp.banking.account.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;

@Schema(description = "Contains the account balance information") public record BalanceResponse(

        @Schema(description = "Bank account number", example = "1234567890")
        String accountNumber,

        @Schema(description = "Available account balance", example = "15000.00")
        BigDecimal balance


) { }