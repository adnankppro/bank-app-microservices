package com.adnan.bankapp.banking.transaction.dto;

import com.adnan.bankapp.banking.transaction.enums.TransactionPurpose; import io.swagger.v3.oas.annotations.media.Schema; import jakarta.validation.constraints.*;

import java.math.BigDecimal;

@Schema(description = "Request to transfer money between bank accounts") public record TransactionRequest(

        @Schema(description = "Receiver's 10-digit bank account number", example = "9876543210")
        @NotBlank(message = "Receiver account number must not be null")
        @Pattern(regexp = "^\\d{10}$", message = "Receiver account number must be 10 digit")
        String receiver,

        @Schema(description = "Sender's 10-digit bank account number", example = "1234567890")
        @NotBlank(message = "Sender account number must not be null")
        @Pattern(regexp = "^\\d{10}$", message = "Sender account number must be 10 digit")
        String sender,

        @Schema(description = "4-digit account PIN", example = "1234")
        @NotBlank(message = "PIN must not be null")
        @Pattern(regexp = "^\\d{4}$", message = "PIN must be 4 digit")
        String pin,

        @Schema(description = "Transfer amount in rupees. Minimum 1 and maximum 100000", example = "2500.00")
        @NotNull(message = "Amount must not be null")
        @DecimalMin(value = "1", message = "Minimum transaction amount is 1 rupees")
        @DecimalMax(value = "100000", message = "Maximum amount per transaction is 100000 rupees")
        @Digits(integer = 6, fraction = 2)
        BigDecimal amount,

        @Schema(description = "Purpose of the transaction", example = "PERSONAL")
        @NotNull(message = "Please select transaction purpose")
        TransactionPurpose purpose


) { }