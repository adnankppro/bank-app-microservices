package com.adnan.bankapp.banking.exception;

import com.bankapp.common.enums.ErrorCode;
import com.bankapp.common.exception.BankAppException;
import org.springframework.http.HttpStatus;

public class DuplicateAccountNumberException extends BankAppException {
    public DuplicateAccountNumberException(String message) {
        super(message, HttpStatus.CONFLICT.value(), ErrorCode.SERVICE_ERROR);
    }
}
