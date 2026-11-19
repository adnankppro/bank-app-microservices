package com.adnan.bankapp.authentication.feign.service;

import com.adnan.bankapp.authentication.feign.client.OtpFeignClient;
import com.bankapp.common.dto.OtpGenerateRequest;
import com.bankapp.common.dto.OtpValidateRequest;
import com.bankapp.common.exception.ServiceException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@Slf4j
@RequiredArgsConstructor
public class OtpClientService {

    private final OtpFeignClient otpFeignClient;

    @Retry(name = "default", fallbackMethod = "defaultOtpFallback")
    @CircuitBreaker(name = "default", fallbackMethod = "defaultOtpFallback")
    public void generate(OtpGenerateRequest request){
        otpFeignClient.generate(request);
    }

    @Retry(name = "default", fallbackMethod = "defaultOtpFallback")
    @CircuitBreaker(name = "default", fallbackMethod = "validateFallback")
    public void validate(OtpValidateRequest request){
        otpFeignClient.validate(request);
    }

}
