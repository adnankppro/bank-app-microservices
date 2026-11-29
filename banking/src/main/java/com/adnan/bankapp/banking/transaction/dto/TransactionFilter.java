package com.adnan.bankapp.banking.transaction.dto;

import com.adnan.bankapp.banking.transaction.enums.TransactionType; import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;

@Schema(description = "Filters used when retrieving transaction history") public record TransactionFilter(

        @Schema(description = "Retrieve transactions with an amount greater than this value", example = "1000.00")
        BigDecimal amountGreaterThan,

        @Schema(description = "Retrieve transactions with an amount less than this value", example = "10000.00")
        BigDecimal amountLessThan,

        @Schema(description = "Filter transactions by type", example = "DEBIT")
        TransactionType type,

        @Schema(description = "Filter transactions by the counterparty account number", example = "9876543210")
        String counterPartyAccountNumber


) { }