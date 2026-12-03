package com.bankapp.common.event;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record DepositCompletedEvent(
        String accountHolderName,
        String email,
        String maskedAccountNumber,
        BigDecimal amount,
        LocalDateTime depositDate
) {}