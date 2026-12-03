package com.adnan.bankapp.authentication.service;
import com.adnan.bankapp.authentication.dto.*;
import com.adnan.bankapp.authentication.entity.Credentials;
import com.adnan.bankapp.authentication.enums.Role;
import com.adnan.bankapp.authentication.exception.DataNotFoundException;
import com.adnan.bankapp.authentication.exception.IncorrectPasswordException;
import com.adnan.bankapp.authentication.exception.InvalidRefreshTokenException;
import com.adnan.bankapp.authentication.exception.UnauthorizedRequestException;
import com.adnan.bankapp.authentication.feign.service.BranchClientService;
import com.adnan.bankapp.authentication.feign.service.OtpClientService;
import com.adnan.bankapp.authentication.feign.service.ProfileClientService;
import com.adnan.bankapp.authentication.repository.UserRepository;
import com.adnan.bankapp.authentication.security.MyUserDetails;
import com.adnan.bankapp.authentication.security.SecurityService;
import com.bankapp.common.dto.CreateProfileRequest;
import com.bankapp.common.dto.OtpGenerateRequest;
import com.bankapp.common.dto.OtpValidateRequest;
import com.bankapp.common.enums.OtpPurpose;
import com.bankapp.common.enums.UserStatus;
import com.bankapp.common.exception.EmailAlreadyExistsException;
import com.bankapp.common.exception.UserIdNotFoundException;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.http.HttpHeaders;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDate;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;



@ExtendWith(MockitoExtension.class)
public class AuthenticationServiceTest {

    @Mock
    RedisTemplate<String, RegisterRequest> redisTemplate;

    @Mock
    ValueOperations<String, RegisterRequest> valueOperations;

    @Mock
    UserRepository repository;

    @Mock
    PasswordEncoder passwordEncoder;

    @Mock
    SecurityService securityService;

    @Mock
    JwtService jwtService;

    @Mock
    RefreshTokenService refreshTokenService;

    @Mock
    ProfileClientService profileClientService;

    @Mock
    BranchClientService branchClientService;

    @Mock
    OtpClientService otpClientService;

    @Mock
    HttpServletResponse response;

    @InjectMocks
    AuthenticationService authenticationService;

    private static final String EMAIL = "adnankppro@gmail.com";
    private static final Long USER_ID = 10L;
    private static final String OTP = "123456";

    private RegisterRequest createRegisterRequest() {
        return new RegisterRequest(
                "Adnan",
                EMAIL,
                "Test address",
                LocalDate.of(2000, 1, 15),
                "BR001"
        );
    }

    private Credentials createCredentials(UserStatus status) {
        Credentials user = new Credentials(EMAIL);
        user.setId(USER_ID);
        user.setRole(Role.USER);
        user.setStatus(status);
        user.setPassword("old-password-hash");
        return user;
    }

    private void assertRefreshCookieCleared() {
        ArgumentCaptor<String> cookieCaptor =
                ArgumentCaptor.forClass(String.class);

        verify(response).addHeader(
                eq(HttpHeaders.SET_COOKIE),
                cookieCaptor.capture()
        );

        String cookie = cookieCaptor.getValue();

        assertAll(
                () -> assertTrue(cookie.startsWith("refreshToken=;")),
                () -> assertTrue(cookie.contains("Path=/auth")),
                () -> assertTrue(cookie.contains("Max-Age=0"))
        );
    }

    @Nested
    class registerTests {

        RegisterRequest request;
        String registerKey;
        OtpGenerateRequest otpRequest;

        @BeforeEach
        public void setUp() {
            request = createRegisterRequest();
            registerKey = "register:" + request.email();
            otpRequest = new OtpGenerateRequest(
                    request.email(),
                    OtpPurpose.REGISTER
            );
        }

        @Test
        public void shouldThrowException_whenEmailAlreadyExists() {
            when(repository.existsByEmail(request.email()))
                    .thenReturn(true);

            assertThrows(
                    EmailAlreadyExistsException.class,
                    () -> authenticationService.register(request)
            );

            verifyNoInteractions(
                    branchClientService,
                    redisTemplate,
                    otpClientService
            );
        }

        @Test
        public void shouldThrowException_whenBranchValidationFails() {
            when(repository.existsByEmail(request.email()))
                    .thenReturn(false);

            RuntimeException exception =
                    new RuntimeException("Branch validation failed");

            doThrow(exception)
                    .when(branchClientService)
                    .exists(request.branchCode());

            RuntimeException actual = assertThrows(
                    RuntimeException.class,
                    () -> authenticationService.register(request)
            );

            assertSame(exception, actual);

            verifyNoInteractions(redisTemplate, otpClientService);
        }

        @Test
        public void shouldThrowException_whenRedisStorageFails() {
            when(repository.existsByEmail(request.email()))
                    .thenReturn(false);
            when(redisTemplate.opsForValue())
                    .thenReturn(valueOperations);

            RuntimeException exception =
                    new RuntimeException("Redis unavailable");

            doThrow(exception)
                    .when(valueOperations)
                    .set(registerKey, request, 5L, TimeUnit.MINUTES);

            RuntimeException actual = assertThrows(
                    RuntimeException.class,
                    () -> authenticationService.register(request)
            );

            assertSame(exception, actual);

            verify(branchClientService).exists(request.branchCode());
            verifyNoInteractions(otpClientService);
        }

        @Test
        public void shouldThrowException_whenOtpGenerationFails() {
            when(repository.existsByEmail(request.email()))
                    .thenReturn(false);
            when(redisTemplate.opsForValue())
                    .thenReturn(valueOperations);

            RuntimeException exception =
                    new RuntimeException("OTP generation failed");

            doThrow(exception)
                    .when(otpClientService)
                    .generate(otpRequest);

            RuntimeException actual = assertThrows(
                    RuntimeException.class,
                    () -> authenticationService.register(request)
            );

            assertSame(exception, actual);

            verify(valueOperations).set(
                    registerKey,
                    request,
                    5L,
                    TimeUnit.MINUTES
            );

            // Current implementation leaves the registration
            // data in Redis when OTP generation fails.
            verify(redisTemplate, never()).delete(registerKey);
        }

        @Test
        public void shouldInitiateRegistration_whenRequestIsValid() {
            when(repository.existsByEmail(request.email()))
                    .thenReturn(false);
            when(redisTemplate.opsForValue())
                    .thenReturn(valueOperations);

            assertDoesNotThrow(
                    () -> authenticationService.register(request)
            );

            verify(branchClientService).exists(request.branchCode());

            verify(valueOperations).set(
                    registerKey,
                    request,
                    5L,
                    TimeUnit.MINUTES
            );

            verify(otpClientService).generate(otpRequest);
            verify(repository, never()).save(any(Credentials.class));
        }
    }

    @Nested
    class verifyRegisterTests {

        VerifyRegisterRequest request;
        RegisterRequest registerRequest;
        String registerKey;
        OtpValidateRequest otpRequest;

        @BeforeEach
        public void setUp() {
            request = new VerifyRegisterRequest(EMAIL, OTP);
            registerRequest = createRegisterRequest();
            registerKey = "register:" + request.email();
            otpRequest = new OtpValidateRequest(
                    request.email(),
                    OtpPurpose.REGISTER,
                    request.otp()
            );

            when(redisTemplate.opsForValue())
                    .thenReturn(valueOperations);
        }

        @Test
        public void shouldThrowException_whenRegistrationDataIsNull() {
            when(valueOperations.get(registerKey)).thenReturn(null);

            assertThrows(
                    DataNotFoundException.class,
                    () -> authenticationService.verifyRegister(request)
            );

            verifyNoInteractions(
                    repository,
                    otpClientService,
                    profileClientService
            );
            verify(redisTemplate, never()).delete(anyString());
        }

        @Test
        public void shouldThrowException_whenEmailAlreadyExists() {
            when(valueOperations.get(registerKey))
                    .thenReturn(registerRequest);
            when(repository.existsByEmail(request.email()))
                    .thenReturn(true);

            assertThrows(
                    EmailAlreadyExistsException.class,
                    () -> authenticationService.verifyRegister(request)
            );

            verifyNoInteractions(
                    otpClientService,
                    profileClientService
            );
            verify(repository, never()).save(any(Credentials.class));
            verify(redisTemplate, never()).delete(anyString());
        }

        @Test
        public void shouldThrowException_whenOtpValidationFails() {
            when(valueOperations.get(registerKey))
                    .thenReturn(registerRequest);
            when(repository.existsByEmail(request.email()))
                    .thenReturn(false);

            RuntimeException exception =
                    new RuntimeException("Invalid OTP");

            doThrow(exception)
                    .when(otpClientService)
                    .validate(otpRequest);

            RuntimeException actual = assertThrows(
                    RuntimeException.class,
                    () -> authenticationService.verifyRegister(request)
            );

            assertSame(exception, actual);

            verify(repository, never()).save(any(Credentials.class));
            verifyNoInteractions(profileClientService);
            verify(redisTemplate, never()).delete(anyString());
        }

        @Test
        public void shouldThrowException_whenSavingCredentialsFails() {
            when(valueOperations.get(registerKey))
                    .thenReturn(registerRequest);
            when(repository.existsByEmail(request.email()))
                    .thenReturn(false);

            RuntimeException exception =
                    new RuntimeException("Database unavailable");

            when(repository.save(any(Credentials.class)))
                    .thenThrow(exception);

            RuntimeException actual = assertThrows(
                    RuntimeException.class,
                    () -> authenticationService.verifyRegister(request)
            );

            assertSame(exception, actual);

            verify(otpClientService).validate(otpRequest);
            verifyNoInteractions(profileClientService);
            verify(redisTemplate, never()).delete(anyString());
        }

        @Test
        public void shouldThrowException_whenProfileCreationFails() {
            when(valueOperations.get(registerKey))
                    .thenReturn(registerRequest);
            when(repository.existsByEmail(request.email()))
                    .thenReturn(false);

            Credentials savedUser = createCredentials(
                    UserStatus.PENDING_ADMIN_VERIFICATION
            );

            when(repository.save(any(Credentials.class)))
                    .thenReturn(savedUser);

            RuntimeException exception =
                    new RuntimeException("Profile service unavailable");

            doThrow(exception)
                    .when(profileClientService)
                    .create(any(CreateProfileRequest.class));

            RuntimeException actual = assertThrows(
                    RuntimeException.class,
                    () -> authenticationService.verifyRegister(request)
            );

            assertSame(exception, actual);

            verify(otpClientService).validate(otpRequest);
            verify(repository).save(any(Credentials.class));
            verify(redisTemplate, never()).delete(anyString());

            // Database rollback is not established by this unit test.
        }

        @Test
        public void shouldCompleteRegistration_whenRequestIsValid() {
            when(valueOperations.get(registerKey))
                    .thenReturn(registerRequest);
            when(repository.existsByEmail(request.email()))
                    .thenReturn(false);

            // Simulate the database assigning an ID.
            when(repository.save(any(Credentials.class)))
                    .thenAnswer(invocation -> {
                        Credentials user = invocation.getArgument(0);
                        user.setId(USER_ID);
                        return user;
                    });

            assertDoesNotThrow(
                    () -> authenticationService.verifyRegister(request)
            );

            verify(otpClientService).validate(otpRequest);

            ArgumentCaptor<Credentials> userCaptor =
                    ArgumentCaptor.forClass(Credentials.class);

            verify(repository).save(userCaptor.capture());

            Credentials savedUser = userCaptor.getValue();

            assertAll(
                    () -> assertEquals(EMAIL, savedUser.getEmail()),
                    () -> assertEquals(Role.USER, savedUser.getRole()),
                    () -> assertEquals(
                            UserStatus.PENDING_ADMIN_VERIFICATION,
                            savedUser.getStatus()
                    ),
                    () -> assertNull(savedUser.getPassword())
            );

            verify(profileClientService).create(
                    new CreateProfileRequest(
                            USER_ID,
                            registerRequest.name(),
                            EMAIL,
                            registerRequest.address(),
                            registerRequest.dateOfBirth(),
                            registerRequest.branchCode(),
                            UserStatus.PENDING_ADMIN_VERIFICATION
                    )
            );

            verify(redisTemplate).delete(registerKey);
            verifyNoInteractions(passwordEncoder);
        }
    }

    @Nested
    class generatePasswordOtpTests {

        PasswordSetupRequest request;
        OtpGenerateRequest otpRequest;

        @BeforeEach
        public void setUp() {
            request = new PasswordSetupRequest(EMAIL);
            otpRequest = new OtpGenerateRequest(
                    request.email(),
                    OtpPurpose.GENERATE_PASSWORD
            );
        }

        @Test
        public void shouldThrowException_whenUserIsNotEligible() {
            when(repository.existsByEmailAndStatus(
                    request.email(),
                    UserStatus.PENDING_PASSWORD_GENERATION
            )).thenReturn(false);

            assertThrows(
                    UnauthorizedRequestException.class,
                    () -> authenticationService.generatePasswordOtp(request)
            );

            verifyNoInteractions(otpClientService);
        }

        @Test
        public void shouldThrowException_whenOtpGenerationFails() {
            when(repository.existsByEmailAndStatus(
                    request.email(),
                    UserStatus.PENDING_PASSWORD_GENERATION
            )).thenReturn(true);

            RuntimeException exception =
                    new RuntimeException("OTP generation failed");

            doThrow(exception)
                    .when(otpClientService)
                    .generate(otpRequest);

            RuntimeException actual = assertThrows(
                    RuntimeException.class,
                    () -> authenticationService.generatePasswordOtp(request)
            );

            assertSame(exception, actual);
        }

        @Test
        public void shouldGenerateOtp_whenUserIsEligible() {
            when(repository.existsByEmailAndStatus(
                    request.email(),
                    UserStatus.PENDING_PASSWORD_GENERATION
            )).thenReturn(true);

            assertDoesNotThrow(
                    () -> authenticationService.generatePasswordOtp(request)
            );

            verify(otpClientService).generate(otpRequest);
        }
    }

    @Nested
    class setPasswordTests {

        VerifyPasswordSetupRequest request;
        Credentials user;
        OtpValidateRequest otpRequest;

        @BeforeEach
        public void setUp() {
            request = new VerifyPasswordSetupRequest(
                    EMAIL,
                    "NewPassword123!",
                    "NewPassword123!",
                    OTP
            );

            user = createCredentials(
                    UserStatus.PENDING_PASSWORD_GENERATION
            );
            user.setPassword(null);

            otpRequest = new OtpValidateRequest(
                    request.email(),
                    OtpPurpose.GENERATE_PASSWORD,
                    request.otp()
            );
        }

        @Test
        public void shouldThrowException_whenPasswordsDoNotMatch() {
            request = new VerifyPasswordSetupRequest(
                    EMAIL,
                    "NewPassword123!",
                    "DifferentPassword123!",
                    OTP
            );

            assertThrows(
                    IncorrectPasswordException.class,
                    () -> authenticationService.setPassword(request)
            );

            verifyNoInteractions(
                    repository,
                    otpClientService,
                    passwordEncoder
            );
        }

        @Test
        public void shouldThrowException_whenUserIsNotEligible() {
            when(repository.getByEmailAndStatus(
                    request.email(),
                    UserStatus.PENDING_PASSWORD_GENERATION
            )).thenReturn(Optional.empty());

            assertThrows(
                    UnauthorizedRequestException.class,
                    () -> authenticationService.setPassword(request)
            );

            verifyNoInteractions(otpClientService, passwordEncoder);
        }

        @Test
        public void shouldThrowException_whenOtpValidationFails() {
            when(repository.getByEmailAndStatus(
                    request.email(),
                    UserStatus.PENDING_PASSWORD_GENERATION
            )).thenReturn(Optional.of(user));

            RuntimeException exception =
                    new RuntimeException("Invalid OTP");

            doThrow(exception)
                    .when(otpClientService)
                    .validate(otpRequest);

            RuntimeException actual = assertThrows(
                    RuntimeException.class,
                    () -> authenticationService.setPassword(request)
            );

            assertSame(exception, actual);

            assertAll(
                    () -> assertNull(user.getPassword()),
                    () -> assertEquals(
                            UserStatus.PENDING_PASSWORD_GENERATION,
                            user.getStatus()
                    )
            );

            verifyNoInteractions(passwordEncoder);
        }

        @Test
        public void shouldThrowException_whenPasswordEncodingFails() {
            when(repository.getByEmailAndStatus(
                    request.email(),
                    UserStatus.PENDING_PASSWORD_GENERATION
            )).thenReturn(Optional.of(user));

            RuntimeException exception =
                    new RuntimeException("Password encoding failed");

            when(passwordEncoder.encode(request.password()))
                    .thenThrow(exception);

            RuntimeException actual = assertThrows(
                    RuntimeException.class,
                    () -> authenticationService.setPassword(request)
            );

            assertSame(exception, actual);
            verify(otpClientService).validate(otpRequest);

            assertAll(
                    () -> assertNull(user.getPassword()),
                    () -> assertEquals(
                            UserStatus.PENDING_PASSWORD_GENERATION,
                            user.getStatus()
                    )
            );
        }

        @Test
        public void shouldSetPasswordAndActivateUser_whenRequestIsValid() {
            when(repository.getByEmailAndStatus(
                    request.email(),
                    UserStatus.PENDING_PASSWORD_GENERATION
            )).thenReturn(Optional.of(user));

            when(passwordEncoder.encode(request.password()))
                    .thenReturn("new-password-hash");

            assertDoesNotThrow(
                    () -> authenticationService.setPassword(request)
            );

            verify(otpClientService).validate(otpRequest);
            verify(passwordEncoder).encode(request.password());

            assertAll(
                    () -> assertEquals(
                            "new-password-hash",
                            user.getPassword()
                    ),
                    () -> assertEquals(
                            UserStatus.ACTIVE,
                            user.getStatus()
                    )
            );
        }
    }

    @Nested
    class loginTests {

        LoginRequest request;
        MyUserDetails userDetails;

        @BeforeEach
        public void setUp() {
            request = new LoginRequest(EMAIL, "Password123!");
            userDetails = new MyUserDetails(
                    createCredentials(UserStatus.ACTIVE)
            );
        }

        @Test
        public void shouldThrowException_whenAuthenticationFails() {
            RuntimeException exception =
                    new RuntimeException("Authentication failed");

            when(securityService.validate(request))
                    .thenThrow(exception);

            RuntimeException actual = assertThrows(
                    RuntimeException.class,
                    () -> authenticationService.login(request, response)
            );

            assertSame(exception, actual);

            verifyNoInteractions(
                    jwtService,
                    refreshTokenService,
                    response
            );
        }

        @Test
        public void shouldThrowException_whenJwtGenerationFails() {
            when(securityService.validate(request))
                    .thenReturn(userDetails);

            RuntimeException exception =
                    new RuntimeException("JWT generation failed");

            when(jwtService.generate(userDetails))
                    .thenThrow(exception);

            RuntimeException actual = assertThrows(
                    RuntimeException.class,
                    () -> authenticationService.login(request, response)
            );

            assertSame(exception, actual);

            verifyNoInteractions(refreshTokenService, response);
        }

        @Test
        public void shouldThrowException_whenRefreshTokenCreationFails() {
            when(securityService.validate(request))
                    .thenReturn(userDetails);
            when(jwtService.generate(userDetails))
                    .thenReturn("access-token");

            RuntimeException exception =
                    new RuntimeException("Refresh token creation failed");

            doThrow(exception)
                    .when(refreshTokenService)
                    .create(USER_ID, response);

            RuntimeException actual = assertThrows(
                    RuntimeException.class,
                    () -> authenticationService.login(request, response)
            );

            assertSame(exception, actual);

            verify(jwtService).generate(userDetails);
        }

        @Test
        public void shouldReturnAccessToken_whenCredentialsAreValid() {
            when(securityService.validate(request))
                    .thenReturn(userDetails);
            when(jwtService.generate(userDetails))
                    .thenReturn("access-token");

            RefreshResponse result =
                    authenticationService.login(request, response);

            assertEquals(
                    new RefreshResponse("Bearer", "access-token"),
                    result
            );

            verify(securityService).validate(request);
            verify(jwtService).generate(userDetails);
            verify(refreshTokenService).create(USER_ID, response);
        }
    }

    @Nested
    class refreshTests {

        String refreshToken;
        MyUserDetails userDetails;

        @BeforeEach
        public void setUp() {
            refreshToken = "raw-token.token-id";
            userDetails = new MyUserDetails(
                    createCredentials(UserStatus.ACTIVE)
            );
        }

        @Test
        public void shouldThrowException_whenRefreshTokenIsInvalid() {
            InvalidRefreshTokenException exception =
                    new InvalidRefreshTokenException(
                            "Invalid refresh token"
                    );

            when(refreshTokenService.verify(refreshToken))
                    .thenThrow(exception);

            InvalidRefreshTokenException actual = assertThrows(
                    InvalidRefreshTokenException.class,
                    () -> authenticationService.refresh(refreshToken)
            );

            assertSame(exception, actual);

            verifyNoInteractions(jwtService);
        }

        @Test
        public void shouldThrowException_whenRefreshTokenIsNull() {
            InvalidRefreshTokenException exception =
                    new InvalidRefreshTokenException(
                            "Invalid refresh token"
                    );

            when(refreshTokenService.verify(null))
                    .thenThrow(exception);

            assertThrows(
                    InvalidRefreshTokenException.class,
                    () -> authenticationService.refresh(null)
            );

            verify(refreshTokenService).verify(null);
            verifyNoInteractions(jwtService);
        }

        @Test
        public void shouldThrowException_whenJwtGenerationFails() {
            when(refreshTokenService.verify(refreshToken))
                    .thenReturn(userDetails);

            RuntimeException exception =
                    new RuntimeException("JWT generation failed");

            when(jwtService.generate(userDetails))
                    .thenThrow(exception);

            RuntimeException actual = assertThrows(
                    RuntimeException.class,
                    () -> authenticationService.refresh(refreshToken)
            );

            assertSame(exception, actual);
        }

        @Test
        public void shouldReturnAccessToken_whenRefreshTokenIsValid() {
            when(refreshTokenService.verify(refreshToken))
                    .thenReturn(userDetails);
            when(jwtService.generate(userDetails))
                    .thenReturn("new-access-token");

            RefreshResponse result =
                    authenticationService.refresh(refreshToken);

            assertEquals(
                    new RefreshResponse("Bearer", "new-access-token"),
                    result
            );

            verify(refreshTokenService).verify(refreshToken);
            verify(jwtService).generate(userDetails);
        }
    }

    @Nested
    class changePasswordTests {

        PasswordChangeRequest request;
        Credentials user;

        @BeforeEach
        public void setUp() {
            request = new PasswordChangeRequest(
                    "OldPassword123!",
                    "NewPassword123!",
                    "NewPassword123!"
            );

            user = createCredentials(UserStatus.ACTIVE);
        }

        @Test
        public void shouldThrowException_whenPasswordsDoNotMatch() {
            request = new PasswordChangeRequest(
                    "OldPassword123!",
                    "NewPassword123!",
                    "DifferentPassword123!"
            );

            assertThrows(
                    IncorrectPasswordException.class,
                    () -> authenticationService.changePassword(
                            request,
                            USER_ID
                    )
            );

            verifyNoInteractions(repository, passwordEncoder);
        }

        @Test
        public void shouldThrowException_whenUserDoesNotExist() {
            when(repository.findById(USER_ID))
                    .thenReturn(Optional.empty());

            assertThrows(
                    UserIdNotFoundException.class,
                    () -> authenticationService.changePassword(
                            request,
                            USER_ID
                    )
            );

            verifyNoInteractions(passwordEncoder);
        }

        @Test
        public void shouldThrowException_whenOldPasswordIsIncorrect() {
            when(repository.findById(USER_ID))
                    .thenReturn(Optional.of(user));

            when(passwordEncoder.matches(
                    request.oldPassword(),
                    "old-password-hash"
            )).thenReturn(false);

            IncorrectPasswordException exception = assertThrows(
                    IncorrectPasswordException.class,
                    () -> authenticationService.changePassword(
                            request,
                            USER_ID
                    )
            );

            assertAll(
                    () -> assertEquals(
                            "Old password is incorrect",
                            exception.getMessage()
                    ),
                    () -> assertEquals(
                            "old-password-hash",
                            user.getPassword()
                    )
            );

            verify(passwordEncoder, never()).encode(anyString());
        }

        @Test
        public void shouldThrowException_whenPasswordEncodingFails() {
            when(repository.findById(USER_ID))
                    .thenReturn(Optional.of(user));

            when(passwordEncoder.matches(
                    request.oldPassword(),
                    "old-password-hash"
            )).thenReturn(true);

            RuntimeException exception =
                    new RuntimeException("Password encoding failed");

            when(passwordEncoder.encode(request.newPassword()))
                    .thenThrow(exception);

            RuntimeException actual = assertThrows(
                    RuntimeException.class,
                    () -> authenticationService.changePassword(
                            request,
                            USER_ID
                    )
            );

            assertSame(exception, actual);
            assertEquals("old-password-hash", user.getPassword());
        }

        @Test
        public void shouldChangePassword_whenRequestIsValid() {
            when(repository.findById(USER_ID))
                    .thenReturn(Optional.of(user));

            when(passwordEncoder.matches(
                    request.oldPassword(),
                    "old-password-hash"
            )).thenReturn(true);

            when(passwordEncoder.encode(request.newPassword()))
                    .thenReturn("new-password-hash");

            assertDoesNotThrow(
                    () -> authenticationService.changePassword(
                            request,
                            USER_ID
                    )
            );

            verify(passwordEncoder).matches(
                    request.oldPassword(),
                    "old-password-hash"
            );
            verify(passwordEncoder).encode(request.newPassword());

            assertAll(
                    () -> assertEquals(
                            "new-password-hash",
                            user.getPassword()
                    ),
                    () -> assertEquals(
                            UserStatus.ACTIVE,
                            user.getStatus()
                    )
            );
        }
    }

    @Nested
    class logoutTests {

        String cookieToken;

        @BeforeEach
        public void setUp() {
            cookieToken = "raw-token.token-id";
        }

        @Test
        public void shouldClearCookie_whenCookieTokenIsNull() {
            assertDoesNotThrow(
                    () -> authenticationService.logout(null, response)
            );

            assertRefreshCookieCleared();
            verifyNoInteractions(refreshTokenService);
        }

        @Test
        public void shouldClearCookieAndRevokeTokens_whenTokenIsFound() {
            when(refreshTokenService.getUserIdFromToken(cookieToken))
                    .thenReturn(USER_ID);

            assertDoesNotThrow(
                    () -> authenticationService.logout(
                            cookieToken,
                            response
                    )
            );

            assertRefreshCookieCleared();

            verify(refreshTokenService)
                    .getUserIdFromToken(cookieToken);
            verify(refreshTokenService)
                    .revokeAllTokenByUserId(USER_ID);
        }

        @Test
        public void shouldNotThrowException_whenCookieTokenIsInvalid() {
            when(refreshTokenService.getUserIdFromToken(cookieToken))
                    .thenThrow(
                            new InvalidRefreshTokenException(
                                    "Invalid refresh token"
                            )
                    );

            assertDoesNotThrow(
                    () -> authenticationService.logout(
                            cookieToken,
                            response
                    )
            );

            assertRefreshCookieCleared();

            verify(refreshTokenService, never())
                    .revokeAllTokenByUserId(anyLong());
        }

        @Test
        public void shouldNotThrowException_whenTokenRevocationFails() {
            when(refreshTokenService.getUserIdFromToken(cookieToken))
                    .thenReturn(USER_ID);

            doThrow(new RuntimeException("Token revocation failed"))
                    .when(refreshTokenService)
                    .revokeAllTokenByUserId(USER_ID);

            assertDoesNotThrow(
                    () -> authenticationService.logout(
                            cookieToken,
                            response
                    )
            );

            assertRefreshCookieCleared();

            verify(refreshTokenService)
                    .revokeAllTokenByUserId(USER_ID);
        }
    }
}