package com.adnan.bankapp.authentication.feign.service;

import com.adnan.bankapp.authentication.feign.client.BranchFeignClient;
import com.bankapp.common.exception.ServiceException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@Slf4j
@RequiredArgsConstructor
public class BranchClientService {

    private final BranchFeignClient branchFeignClient;

    @Retry(name = "default")
    @CircuitBreaker(name = "default")
    public void exists(String branchCode){
        branchFeignClient.exists(branchCode);
    }

}
