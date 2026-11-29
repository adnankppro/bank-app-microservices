package com.adnan.bankapp.banking.account.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;

@Schema(description = "Contains account type details and transaction limits") public record AccountTypeDetails(

        @Schema(description = "Name of the account type", example = "SAVINGS")
        String accountTypeName,

        @Schema(description = "Maximum total amount that can be sent daily", example = "100000.00")
        BigDecimal dailySendTransactionAmountLimit,

        @Schema(description = "Maximum number of outgoing transactions per day", example = "10")
        Long dailySendTransactionCountLimit,

        @Schema(description = "Maximum total amount that can be received daily", example = "200000.00")
        BigDecimal dailyReceiveTransactionAmountLimit,

        @Schema(description = "Maximum number of incoming transactions per day", example = "20")
        Long dailyReceiveTransactionCountLimit,

        @Schema(description = "Maximum amount allowed for a single outgoing transaction", example = "50000.00")
        BigDecimal maxSendTransactionAmount


) { }