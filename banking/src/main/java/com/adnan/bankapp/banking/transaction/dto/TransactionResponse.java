package com.adnan.bankapp.banking.transaction.dto;

import com.adnan.bankapp.banking.transaction.enums.TransactionPurpose; import com.adnan.bankapp.banking.transaction.enums.TransactionType; import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal; import java.time.LocalDateTime;

@Schema(description = "Contains the details of a bank transaction") public record TransactionResponse(

        @Schema(description = "Type of transaction", example = "DEBIT")
        TransactionType transactionType,

        @Schema(description = "Name of the counterparty", example = "John")
        String name,

        @Schema(description = "Counterparty bank account number", example = "9876543210")
        String accountNumber,

        @Schema(description = "Transaction amount in rupees", example = "2500.00")
        BigDecimal amount,

        @Schema(description = "Date and time of the transaction", example = "2026-11-28T15:30:00")
        LocalDateTime time,

        @Schema(description = "Purpose of the transaction", example = "PERSONAL")
        TransactionPurpose transactionPurpose


) { }