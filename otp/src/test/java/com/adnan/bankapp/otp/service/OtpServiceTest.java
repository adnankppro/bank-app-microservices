package com.adnan.bankapp.otp.service;
import com.adnan.bankapp.otp.producer.OtpEventProducer;
import com.bankapp.common.dto.OtpGenerateRequest;
import com.bankapp.common.dto.OtpValidateRequest;
import com.bankapp.common.enums.OtpPurpose;
import com.bankapp.common.exception.InvalidOtpException;
import com.bankapp.common.exception.OtpGenerateLimitExceededException;
import com.bankapp.common.exception.OtpValidateLimitExceededException;
import com.bankapp.common.exception.ServiceException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.security.SecureRandom;
import java.time.Duration;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class OtpServiceTest {

    @Mock
    StringRedisTemplate redisTemplate;
    @Mock
    PasswordEncoder passwordEncoder;
    @Mock
    SecureRandom secureRandom;
    @Mock
    OtpEventProducer otpEventProducer;
    @Mock
    ValueOperations<String, String> valueOperations;

    @InjectMocks
    OtpService otpService;

    @BeforeEach
    public void setUp(){
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
    }

    @Nested
    class generateTests{

        String otpKey;
        String lastHourCountKey;
        String recentGenerationKey;
        OtpGenerateRequest request;

        @BeforeEach
        public void setUp(){
            request = new OtpGenerateRequest("adnankppro@gmail.com", OtpPurpose.GENERATE_PASSWORD);
            otpKey = "otp:"+request.email()+":"+request.otpPurpose();
            lastHourCountKey = "otp:count:lastHour:"+request.email()+":"+request.otpPurpose();
            recentGenerationKey = "otp:count:recent:"+request.email()+":"+request.otpPurpose();
        }

        @Test
        public void shouldThrowException_whenRecentlyGeneratedIsNull(){

            when(valueOperations.setIfAbsent(recentGenerationKey, "1", Duration.ofSeconds(120))).thenReturn(null);

            assertThrows(ServiceException.class, () -> otpService.generate(request));

            verify(valueOperations, never()).set(any(), any(), any());
            verify(otpEventProducer, never()).publish(any());
        }

        @Test
        public void shouldThrowException_whenRecentlyGeneratedIsFalse(){

            when(valueOperations.setIfAbsent(recentGenerationKey, "1", Duration.ofSeconds(120))).thenReturn(Boolean.FALSE);

            assertThrows(OtpGenerateLimitExceededException.class, () -> otpService.generate(request));

            verify(valueOperations, never()).set(any(), any(), any());
            verify(otpEventProducer, never()).publish(any());
        }

        @Test
        public void shouldThrowException_whenLastHourCountIsNull(){

            when(valueOperations.setIfAbsent(recentGenerationKey, "1", Duration.ofSeconds(120))).thenReturn(Boolean.TRUE);
            when(valueOperations.increment(lastHourCountKey)).thenReturn(null);

            assertThrows(ServiceException.class, () -> otpService.generate(request));

            verify(valueOperations, never()).set(any(), any(), any());
            verify(otpEventProducer, never()).publish(any());
        }

        @Test
        public void shouldThrowException_whenLastHourLimitIsExceeded(){

            when(valueOperations.setIfAbsent(recentGenerationKey, "1", Duration.ofSeconds(120))).thenReturn(Boolean.TRUE);
            when(valueOperations.increment(lastHourCountKey)).thenReturn(6L);
            when(redisTemplate.getExpire(lastHourCountKey, TimeUnit.MINUTES)).thenReturn(30L);

            assertThrows(OtpGenerateLimitExceededException.class, () -> otpService.generate(request));

            verify(otpEventProducer, never()).publish(any());
            verify(valueOperations, never()).set(any(), any(), any());
        }

        @Test
        public void shouldGenerateOtp(){

            when(valueOperations.setIfAbsent(recentGenerationKey, "1", Duration.ofSeconds(120))).thenReturn(Boolean.TRUE);
            when(valueOperations.increment(lastHourCountKey)).thenReturn(1L);
            when(redisTemplate.getExpire(lastHourCountKey, TimeUnit.MINUTES)).thenReturn(-1L);

            assertDoesNotThrow(() -> otpService.generate(request));

            verify(valueOperations).set(any(), any(), any());
            verify(otpEventProducer).publish(any());
        }
    }

    @Nested
    class validateTests{

        String otpKey;
        String failedAttemptKey;
        OtpValidateRequest request;

        @BeforeEach
        public void setUp(){
            request = new OtpValidateRequest("adnankppro@gmail.com", OtpPurpose.REGISTER, "123456");
            otpKey = "otp:"+request.email()+":"+request.otpPurpose();
            failedAttemptKey = "otp:failedAttempt"+request.email()+":"+request.otpPurpose();
        }

        @Test
        public void shouldThrowException_whenFailedAttemptIsNull(){
            when(valueOperations.increment(failedAttemptKey)).thenReturn(null);

            assertThrows(ServiceException.class, () -> otpService.validate(request));

            verify(redisTemplate, never()).delete(anyString());
        }

        @Test
        public void shouldThrowException_whenValidationAttemptLimitReach(){
            when(valueOperations.increment(failedAttemptKey)).thenReturn(6L);
            when(redisTemplate.getExpire(failedAttemptKey)).thenReturn(20L);

            assertThrows(OtpValidateLimitExceededException.class, () -> otpService.validate(request));

            verify(redisTemplate).delete(otpKey);
            verify(redisTemplate, never()).delete(failedAttemptKey);
        }

        @Test
        public void shouldThrowException_whenOtpIsNull(){
            when(valueOperations.increment(failedAttemptKey)).thenReturn(1L);
            when(redisTemplate.getExpire(failedAttemptKey)).thenReturn(-1L);
            when(valueOperations.get(otpKey)).thenReturn(null);

            assertThrows(InvalidOtpException.class, () -> otpService.validate(request));

            verify(redisTemplate, never()).delete(anyString());
        }

        @Test
        public void shouldThrowException_whenOtpIsNotCorrect(){

            when(valueOperations.increment(failedAttemptKey)).thenReturn(1L);
            when(redisTemplate.getExpire(failedAttemptKey)).thenReturn(-1L);
            when(valueOperations.get(otpKey)).thenReturn("111111");
            when(passwordEncoder.matches(anyString(), anyString())).thenReturn(false);

            assertThrows(InvalidOtpException.class, () -> otpService.validate(request));

            verify(redisTemplate, never()).delete(anyString());
        }

        @Test
        public void shouldNotThrowException_whenOtpIsCorrect(){

            when(valueOperations.increment(failedAttemptKey)).thenReturn(1L);
            when(redisTemplate.getExpire(failedAttemptKey)).thenReturn(-1L);
            when(valueOperations.get(otpKey)).thenReturn("111111");
            when(passwordEncoder.matches(anyString(), anyString())).thenReturn(true);

            assertDoesNotThrow(() -> otpService.validate(request));

            verify(redisTemplate, times(3)).delete(anyString());
        }
    }

}
