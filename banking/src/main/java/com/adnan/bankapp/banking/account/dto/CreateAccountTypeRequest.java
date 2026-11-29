package com.adnan.bankapp.banking.account.dto;

import io.swagger.v3.oas.annotations.media.Schema; import jakarta.validation.constraints.NotBlank; import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

@Schema(description = "Request to create a new bank account type with transaction limits") public record CreateAccountTypeRequest(

        @Schema(description = "Name of the new account type", example = "SAVINGS")
        @NotBlank(message = "accountTypeName must not be null.")
        String accountTypeName,

        @Schema(description = "Daily outgoing transaction amount limit", example = "100000.00")
        @NotNull(message = "dailySendTransactionAmountLimit must not be null.")
        BigDecimal dailySendTransactionAmountLimit,

        @Schema(description = "Maximum number of outgoing transactions per day", example = "10")
        @NotNull(message = "dailySendTransactionCountLimit must not be null.")
        Long dailySendTransactionCountLimit,

        @Schema(description = "Daily incoming transaction amount limit", example = "200000.00")
        @NotNull(message = "dailyReceiveTransactionAmountLimit must not be null.")
        BigDecimal dailyReceiveTransactionAmountLimit,

        @Schema(description = "Maximum number of incoming transactions per day", example = "20")
        @NotNull(message = "dailyReceiveTransactionCountLimit must not be null.")
        Long dailyReceiveTransactionCountLimit,

        @Schema(description = "Maximum amount allowed for a single outgoing transaction", example = "50000.00")
        @NotNull(message = "maxSendTransactionAmount must not be null.")
        BigDecimal maxSendTransactionAmount


) { }