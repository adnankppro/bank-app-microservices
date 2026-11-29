package com.adnan.bankapp.banking.transaction.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal; import java.time.LocalDateTime;

@Schema(description = "Contains the details of a successful deposit") public record DepositResponse(

        @Schema(description = "Account number where the money was deposited", example = "1234567890")
        String accountNumber,

        @Schema(description = "Deposited amount in rupees", example = "5000.00")
        BigDecimal amount,

        @Schema(description = "Date and time of the deposit", example = "2026-11-28T15:30:00")
        LocalDateTime time


) { }