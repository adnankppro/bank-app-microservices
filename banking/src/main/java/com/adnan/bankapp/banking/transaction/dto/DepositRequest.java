package com.adnan.bankapp.banking.transaction.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record DepositRequest(@NotBlank(message = "Receiver account number must not be null")
                             @Pattern(regexp = "^\\d{10}$", message = "Receiver account number must be 10 digit")
                             String accountNumber,
                             @NotNull(message = "Amount must not be null")
                             @DecimalMin(value = "100", message = "Minimum transaction amount is 100 rupees")
                             @DecimalMax(value = "500000", message = "Maximum amount per deposit is 500000 rupees")
                             @Digits(integer = 6,fraction = 0, message = "No fraction for deposit")
                             BigDecimal amount) {
}
