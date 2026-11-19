package com.adnan.bankapp.otp.exception.handler;

import com.bankapp.common.dto.ErrorResponse;
import com.bankapp.common.exception.BankAppException;
import com.bankapp.common.exception.handler.BankAppGlobalExceptionHandler;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.LocalDateTime;

@RestControllerAdvice
public class GlobalExceptionHandler extends BankAppGlobalExceptionHandler {

}
