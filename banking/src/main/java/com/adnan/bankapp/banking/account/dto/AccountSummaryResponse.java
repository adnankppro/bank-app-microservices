package com.adnan.bankapp.banking.account.dto;

import com.adnan.bankapp.banking.account.enums.AccountStatus;

public record AccountSummaryResponse(
        String accountNumber,
        String accountType,
        AccountStatus status
) {
}
