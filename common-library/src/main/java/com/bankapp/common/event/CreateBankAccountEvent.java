package com.bankapp.common.event;

public record CreateBankAccountEvent(Long userId,
                                     String accountHolderName,
                                     String accountHolderEmail,
                                     Long accountTypeId,
                                     String branchCode) {
}
