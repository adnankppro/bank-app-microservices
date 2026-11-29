package com.adnan.bankapp.banking.transaction.dto;

import io.swagger.v3.oas.annotations.media.Schema; import jakarta.validation.constraints.*;

import java.math.BigDecimal;

@Schema(description = "Request to deposit money into a bank account") public record DepositRequest(

        @Schema(description = "10-digit receiver account number", example = "1234567890")
        @NotBlank(message = "Receiver account number must not be null")
        @Pattern(regexp = "^\\d{10}$", message = "Receiver account number must be 10 digit")
        String accountNumber,

        @Schema(description = "Deposit amount in rupees. Minimum 100 and maximum 500000", example = "5000")
        @NotNull(message = "Amount must not be null")
        @DecimalMin(value = "100", message = "Minimum transaction amount is 100 rupees")
        @DecimalMax(value = "500000", message = "Maximum amount per deposit is 500000 rupees")
        @Digits(integer = 6, fraction = 0, message = "No fraction for deposit")
        BigDecimal amount


) { }