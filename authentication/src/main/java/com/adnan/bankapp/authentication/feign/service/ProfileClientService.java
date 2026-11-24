package com.adnan.bankapp.authentication.feign.service;

import com.adnan.bankapp.authentication.feign.client.ProfileFeignClient;
import com.bankapp.common.dto.CreateProfileRequest;
import com.bankapp.common.dto.ProfileResponse;
import com.bankapp.common.exception.ServiceException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@Slf4j
@RequiredArgsConstructor
public class ProfileClientService {

    private final ProfileFeignClient profileFeignClient;

    @Retry(name = "default")
    @CircuitBreaker(name = "default", fallbackMethod = "createFallback")
    public void create(CreateProfileRequest request){
        profileFeignClient.create(request);
    }

    @Retry(name = "default")
    @CircuitBreaker(name = "default")
    public ProfileResponse getById(Long id){
        return profileFeignClient.getById(id);
    }

}
