package com.bankapp.common.event;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record TransactionCompletedEvent(
        String senderName,
        String senderEmail,
        String senderAccountNumber,
        String receiverName,
        String receiverEmail,
        String receiverAccountNumber,
        BigDecimal amount,
        LocalDateTime transactionDate
) {}
