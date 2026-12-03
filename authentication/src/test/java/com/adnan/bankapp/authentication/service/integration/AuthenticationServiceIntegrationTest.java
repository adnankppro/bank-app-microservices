package com.adnan.bankapp.authentication.service.integration;

import com.adnan.bankapp.authentication.dto.*;
import com.adnan.bankapp.authentication.entity.Credentials;
import com.adnan.bankapp.authentication.entity.RefreshToken;
import com.adnan.bankapp.authentication.enums.Role;
import com.adnan.bankapp.authentication.exception.*;
import com.adnan.bankapp.authentication.feign.service.BranchClientService;
import com.adnan.bankapp.authentication.feign.service.OtpClientService;
import com.adnan.bankapp.authentication.feign.service.ProfileClientService;

import com.adnan.bankapp.authentication.repository.RefreshTokenRepository;
import com.adnan.bankapp.authentication.repository.UserRepository;
import com.adnan.bankapp.authentication.service.AuthenticationService;
import com.adnan.bankapp.authentication.service.JwtService;
import com.bankapp.common.dto.CreateProfileRequest;
import com.bankapp.common.dto.OtpGenerateRequest;
import com.bankapp.common.dto.OtpValidateRequest;
import com.bankapp.common.enums.OtpPurpose;
import com.bankapp.common.enums.UserStatus;
import com.bankapp.common.exception.EmailAlreadyExistsException;
import com.bankapp.common.exception.UserIdNotFoundException;
import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;


@SpringBootTest(
        classes = com.adnan.bankapp.authentication.service.integration.config.AuthenticationIntegrationTestConfiguration.class,
        properties = {
                "spring.config.location="
                        + "classpath:/application-integration-test.yml"
        }
)
public class AuthenticationServiceIntegrationTest {

    @Autowired
    AuthenticationService authenticationService;

    @Autowired
    UserRepository userRepository;

    @Autowired
    RefreshTokenRepository refreshTokenRepository;

    @Autowired
    RedisTemplate<String, RegisterRequest> redisTemplate;

    @Autowired
    PasswordEncoder passwordEncoder;

    @Autowired
    JwtService jwtService;

    @MockitoBean
    OtpClientService otpClientService;

    @MockitoBean
    ProfileClientService profileClientService;

    @MockitoBean
    BranchClientService branchClientService;

    private static final String EMAIL = "adnankppro@gmail.com";
    private static final String PASSWORD = "Password123!";
    private static final String NEW_PASSWORD = "NewPassword123!";
    private static final String OTP = "123456";
    private static final String REGISTER_KEY = "register:" + EMAIL;

    @BeforeEach
    public void cleanUp() {
        // Delete child records before parent records.
        refreshTokenRepository.deleteAllInBatch();
        userRepository.deleteAllInBatch();

        redisTemplate.delete(REGISTER_KEY);
    }

    private RegisterRequest createRegisterRequest() {
        return new RegisterRequest(
                "Adnan",
                EMAIL,
                "Test address",
                LocalDate.of(2000, 1, 15),
                "BR001"
        );
    }

    private Credentials saveUser(UserStatus status) {
        Credentials user = new Credentials(EMAIL);
        user.setRole(Role.USER);
        user.setStatus(status);
        user.setPassword(passwordEncoder.encode(PASSWORD));

        return userRepository.saveAndFlush(user);
    }

    private Credentials findUser() {
        return userRepository.getByEmail(EMAIL).orElseThrow();
    }

    private void storeRegistration(RegisterRequest request) {
        redisTemplate.opsForValue().set(
                REGISTER_KEY,
                request,
                5,
                TimeUnit.MINUTES
        );
    }

    private String extractRefreshCookie(
            MockHttpServletResponse response
    ) {
        String header = response.getHeader(HttpHeaders.SET_COOKIE);

        assertNotNull(
                header,
                "A refresh-token cookie should be present"
        );

        String cookiePair = header.split(";", 2)[0];

        assertTrue(cookiePair.startsWith("refreshToken="));

        return cookiePair.substring("refreshToken=".length());
    }

    private void assertCookieCleared(
            MockHttpServletResponse response
    ) {
        String header = response.getHeader(HttpHeaders.SET_COOKIE);

        assertNotNull(header);

        assertAll(
                () -> assertTrue(
                        header.startsWith("refreshToken=;")
                ),
                () -> assertTrue(
                        header.contains("Max-Age=0")
                ),
                () -> assertTrue(
                        header.contains("Path=/auth")
                )
        );
    }

    private void assertAccessToken(
            RefreshResponse response,
            Long expectedUserId
    ) {
        assertNotNull(response);
        assertEquals("Bearer", response.type());
        assertNotNull(response.token());

        Claims claims = jwtService.extractClaims(response.token());

        assertAll(
                () -> assertEquals(
                        EMAIL,
                        claims.getSubject()
                ),
                () -> assertEquals(
                        expectedUserId,
                        claims.get("id", Long.class)
                ),
                () -> assertEquals(
                        Role.USER.name(),
                        claims.get("role", String.class)
                )
        );
    }

    private String saveRefreshToken(
            Credentials user,
            Instant expiresAt,
            boolean revoked
    ) {
        String rawToken = UUID.randomUUID().toString();
        String tokenId = UUID.randomUUID().toString();

        RefreshToken token = new RefreshToken();
        token.setUser(user);
        token.setTokenId(tokenId);
        token.setToken(passwordEncoder.encode(rawToken));
        token.setCreatedAt(Instant.now());
        token.setExpiresAt(expiresAt);
        token.setRevoked(revoked);

        refreshTokenRepository.saveAndFlush(token);

        return rawToken + "." + tokenId;
    }

    @Nested
    class registerTests {

        RegisterRequest request;

        @BeforeEach
        public void setUp() {
            request = createRegisterRequest();
        }

        @Test
        public void shouldStoreRegistrationAndGenerateOtp_whenRequestIsValid() {
            authenticationService.register(request);

            RegisterRequest storedRequest =
                    redisTemplate.opsForValue().get(REGISTER_KEY);

            Long ttl = redisTemplate.getExpire(
                    REGISTER_KEY,
                    TimeUnit.SECONDS
            );

            assertEquals(request, storedRequest);
            assertNotNull(ttl);
            assertTrue(ttl > 0 && ttl <= 300);

            assertFalse(userRepository.existsByEmail(EMAIL));

            verify(branchClientService).exists(request.branchCode());

            verify(otpClientService).generate(
                    new OtpGenerateRequest(
                            EMAIL,
                            OtpPurpose.REGISTER
                    )
            );

            verifyNoInteractions(profileClientService);
        }

        @Test
        public void shouldThrowException_whenEmailAlreadyExists() {
            saveUser(UserStatus.ACTIVE);

            assertThrows(
                    EmailAlreadyExistsException.class,
                    () -> authenticationService.register(request)
            );

            assertNull(
                    redisTemplate.opsForValue().get(REGISTER_KEY)
            );

            assertEquals(1L, userRepository.count());

            verifyNoInteractions(
                    branchClientService,
                    otpClientService,
                    profileClientService
            );
        }

        @Test
        public void shouldNotStoreRegistration_whenBranchValidationFails() {
            RuntimeException exception =
                    new RuntimeException("Branch not found");

            doThrow(exception)
                    .when(branchClientService)
                    .exists(request.branchCode());

            RuntimeException actual = assertThrows(
                    RuntimeException.class,
                    () -> authenticationService.register(request)
            );

            assertSame(exception, actual);

            assertNull(
                    redisTemplate.opsForValue().get(REGISTER_KEY)
            );

            assertEquals(0L, userRepository.count());

            verifyNoInteractions(
                    otpClientService,
                    profileClientService
            );
        }

        @Test
        public void shouldKeepRegistrationData_whenOtpGenerationFails() {
            OtpGenerateRequest otpRequest = new OtpGenerateRequest(
                    EMAIL,
                    OtpPurpose.REGISTER
            );

            RuntimeException exception =
                    new RuntimeException("OTP service unavailable");

            doThrow(exception)
                    .when(otpClientService)
                    .generate(otpRequest);

            RuntimeException actual = assertThrows(
                    RuntimeException.class,
                    () -> authenticationService.register(request)
            );

            assertSame(exception, actual);

            // This documents the current implementation:
            // Redis data is written before OTP generation.
            assertEquals(
                    request,
                    redisTemplate.opsForValue().get(REGISTER_KEY)
            );

            assertEquals(0L, userRepository.count());
        }
    }

    @Nested
    class verifyRegisterTests {

        RegisterRequest registerRequest;
        VerifyRegisterRequest request;
        OtpValidateRequest otpRequest;

        @BeforeEach
        public void setUp() {
            registerRequest = createRegisterRequest();
            request = new VerifyRegisterRequest(EMAIL, OTP);

            otpRequest = new OtpValidateRequest(
                    EMAIL,
                    OtpPurpose.REGISTER,
                    OTP
            );
        }

        @Test
        public void shouldPersistUserAndDeleteRegistration_whenRequestIsValid() {
            storeRegistration(registerRequest);

            authenticationService.verifyRegister(request);

            Credentials savedUser = findUser();

            assertAll(
                    () -> assertNotNull(savedUser.getId()),
                    () -> assertEquals(
                            EMAIL,
                            savedUser.getEmail()
                    ),
                    () -> assertEquals(
                            Role.USER,
                            savedUser.getRole()
                    ),
                    () -> assertEquals(
                            UserStatus.PENDING_ADMIN_VERIFICATION,
                            savedUser.getStatus()
                    ),
                    () -> assertNull(savedUser.getPassword()),
                    () -> assertNull(
                            redisTemplate.opsForValue().get(REGISTER_KEY)
                    ),
                    () -> assertEquals(
                            1L,
                            userRepository.count()
                    )
            );

            verify(otpClientService).validate(otpRequest);

            verify(profileClientService).create(
                    new CreateProfileRequest(
                            savedUser.getId(),
                            registerRequest.name(),
                            EMAIL,
                            registerRequest.address(),
                            registerRequest.dateOfBirth(),
                            registerRequest.branchCode(),
                            UserStatus.PENDING_ADMIN_VERIFICATION
                    )
            );
        }

        @Test
        public void shouldThrowException_whenRegistrationDataIsMissing() {
            assertThrows(
                    DataNotFoundException.class,
                    () -> authenticationService.verifyRegister(request)
            );

            assertEquals(0L, userRepository.count());

            verifyNoInteractions(
                    otpClientService,
                    profileClientService
            );
        }

        @Test
        public void shouldThrowException_whenEmailAlreadyExists() {
            storeRegistration(registerRequest);
            Credentials originalUser = saveUser(UserStatus.ACTIVE);

            assertThrows(
                    EmailAlreadyExistsException.class,
                    () -> authenticationService.verifyRegister(request)
            );

            Credentials persistedUser = findUser();

            assertAll(
                    () -> assertEquals(
                            1L,
                            userRepository.count()
                    ),
                    () -> assertEquals(
                            originalUser.getId(),
                            persistedUser.getId()
                    ),
                    () -> assertEquals(
                            UserStatus.ACTIVE,
                            persistedUser.getStatus()
                    ),
                    () -> assertEquals(
                            registerRequest,
                            redisTemplate.opsForValue().get(REGISTER_KEY)
                    )
            );

            verifyNoInteractions(
                    otpClientService,
                    profileClientService
            );
        }

        @Test
        public void shouldNotPersistUser_whenOtpValidationFails() {
            storeRegistration(registerRequest);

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

            assertEquals(0L, userRepository.count());

            assertEquals(
                    registerRequest,
                    redisTemplate.opsForValue().get(REGISTER_KEY)
            );

            verifyNoInteractions(profileClientService);
        }

        @Test
        public void shouldRollbackCredentials_whenProfileCreationFails() {
            storeRegistration(registerRequest);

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

            // Check the real database after the service transaction ends.
            assertFalse(userRepository.existsByEmail(EMAIL));
            assertEquals(0L, userRepository.count());

            assertEquals(
                    registerRequest,
                    redisTemplate.opsForValue().get(REGISTER_KEY)
            );

            verify(otpClientService).validate(otpRequest);
            verify(profileClientService)
                    .create(any(CreateProfileRequest.class));
        }
    }

    @Nested
    class generatePasswordOtpTests {

        PasswordSetupRequest request;

        @BeforeEach
        public void setUp() {
            request = new PasswordSetupRequest(EMAIL);
        }

        @Test
        public void shouldGenerateOtp_whenUserIsEligible() {
            saveUser(UserStatus.PENDING_PASSWORD_GENERATION);

            authenticationService.generatePasswordOtp(request);

            verify(otpClientService).generate(
                    new OtpGenerateRequest(
                            EMAIL,
                            OtpPurpose.GENERATE_PASSWORD
                    )
            );

            assertEquals(
                    UserStatus.PENDING_PASSWORD_GENERATION,
                    findUser().getStatus()
            );
        }

        @Test
        public void shouldThrowException_whenUserDoesNotExist() {
            assertThrows(
                    UnauthorizedRequestException.class,
                    () -> authenticationService.generatePasswordOtp(request)
            );

            verifyNoInteractions(otpClientService);
        }

        @ParameterizedTest
        @EnumSource(
                value = UserStatus.class,
                names = "PENDING_PASSWORD_GENERATION",
                mode = EnumSource.Mode.EXCLUDE
        )
        public void shouldThrowException_whenUserStatusIsNotEligible(
                UserStatus status
        ) {
            saveUser(status);

            assertThrows(
                    UnauthorizedRequestException.class,
                    () -> authenticationService.generatePasswordOtp(request)
            );

            assertEquals(status, findUser().getStatus());

            verifyNoInteractions(otpClientService);
        }
    }

    @Nested
    class setPasswordTests {

        VerifyPasswordSetupRequest request;
        OtpValidateRequest otpRequest;

        @BeforeEach
        public void setUp() {
            request = new VerifyPasswordSetupRequest(
                    EMAIL,
                    NEW_PASSWORD,
                    NEW_PASSWORD,
                    OTP
            );

            otpRequest = new OtpValidateRequest(
                    EMAIL,
                    OtpPurpose.GENERATE_PASSWORD,
                    OTP
            );
        }

        @Test
        public void shouldPersistPasswordAndActivateUser_whenRequestIsValid() {
            saveUser(UserStatus.PENDING_PASSWORD_GENERATION);

            authenticationService.setPassword(request);

            Credentials persistedUser = findUser();

            assertAll(
                    () -> assertEquals(
                            UserStatus.ACTIVE,
                            persistedUser.getStatus()
                    ),
                    () -> assertNotEquals(
                            NEW_PASSWORD,
                            persistedUser.getPassword()
                    ),
                    () -> assertTrue(
                            passwordEncoder.matches(
                                    NEW_PASSWORD,
                                    persistedUser.getPassword()
                            )
                    ),
                    () -> assertFalse(
                            passwordEncoder.matches(
                                    PASSWORD,
                                    persistedUser.getPassword()
                            )
                    )
            );

            verify(otpClientService).validate(otpRequest);
        }

        @Test
        public void shouldNotChangeUser_whenPasswordsDoNotMatch() {
            Credentials originalUser =
                    saveUser(UserStatus.PENDING_PASSWORD_GENERATION);

            request = new VerifyPasswordSetupRequest(
                    EMAIL,
                    NEW_PASSWORD,
                    "DifferentPassword123!",
                    OTP
            );

            assertThrows(
                    IncorrectPasswordException.class,
                    () -> authenticationService.setPassword(request)
            );

            Credentials persistedUser = findUser();

            assertAll(
                    () -> assertEquals(
                            originalUser.getPassword(),
                            persistedUser.getPassword()
                    ),
                    () -> assertEquals(
                            UserStatus.PENDING_PASSWORD_GENERATION,
                            persistedUser.getStatus()
                    )
            );

            verifyNoInteractions(otpClientService);
        }

        @Test
        public void shouldThrowException_whenUserDoesNotExist() {
            assertThrows(
                    UnauthorizedRequestException.class,
                    () -> authenticationService.setPassword(request)
            );

            assertEquals(0L, userRepository.count());

            verifyNoInteractions(otpClientService);
        }

        @Test
        public void shouldNotChangeUser_whenUserIsAlreadyActive() {
            Credentials originalUser = saveUser(UserStatus.ACTIVE);

            assertThrows(
                    UnauthorizedRequestException.class,
                    () -> authenticationService.setPassword(request)
            );

            Credentials persistedUser = findUser();

            assertAll(
                    () -> assertEquals(
                            originalUser.getPassword(),
                            persistedUser.getPassword()
                    ),
                    () -> assertEquals(
                            UserStatus.ACTIVE,
                            persistedUser.getStatus()
                    )
            );

            verifyNoInteractions(otpClientService);
        }

        @Test
        public void shouldNotChangeUser_whenOtpValidationFails() {
            Credentials originalUser =
                    saveUser(UserStatus.PENDING_PASSWORD_GENERATION);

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

            Credentials persistedUser = findUser();

            assertAll(
                    () -> assertEquals(
                            originalUser.getPassword(),
                            persistedUser.getPassword()
                    ),
                    () -> assertEquals(
                            UserStatus.PENDING_PASSWORD_GENERATION,
                            persistedUser.getStatus()
                    )
            );
        }
    }

    @Nested
    class loginTests {

        LoginRequest request;
        MockHttpServletResponse response;

        @BeforeEach
        public void setUp() {
            request = new LoginRequest(EMAIL, PASSWORD);
            response = new MockHttpServletResponse();
        }

        @Test
        public void shouldReturnJwtAndStoreRefreshToken_whenCredentialsAreValid() {
            Credentials user = saveUser(UserStatus.ACTIVE);

            RefreshResponse result =
                    authenticationService.login(request, response);

            assertAccessToken(result, user.getId());

            String cookieToken = extractRefreshCookie(response);
            String[] parts = cookieToken.split("\\.");

            assertEquals(2, parts.length);

            List<RefreshToken> tokens =
                    refreshTokenRepository.findAll();

            assertEquals(1, tokens.size());

            RefreshToken storedToken = tokens.getFirst();

            assertAll(
                    () -> assertEquals(
                            parts[1],
                            storedToken.getTokenId()
                    ),
                    () -> assertNotEquals(
                            parts[0],
                            storedToken.getToken()
                    ),
                    () -> assertTrue(
                            passwordEncoder.matches(
                                    parts[0],
                                    storedToken.getToken()
                            )
                    ),
                    () -> assertFalse(
                            storedToken.isRevoked()
                    ),
                    () -> assertTrue(
                            storedToken.getExpiresAt()
                                    .isAfter(Instant.now())
                    ),
                    () -> assertEquals(
                            user.getId(),
                            refreshTokenRepository
                                    .getUserIdByTokenId(parts[1])
                                    .orElseThrow()
                    )
            );

            String header =
                    response.getHeader(HttpHeaders.SET_COOKIE);

            assertNotNull(header);

            assertAll(
                    () -> assertTrue(
                            header.contains("HttpOnly")
                    ),
                    () -> assertTrue(
                            header.contains("Secure")
                    ),
                    () -> assertTrue(
                            header.contains("Path=/auth")
                    ),
                    () -> assertTrue(
                            header.contains("Max-Age=1209600")
                    )
            );
        }

        @Test
        public void shouldThrowException_whenPasswordIsIncorrect() {
            saveUser(UserStatus.ACTIVE);

            request = new LoginRequest(
                    EMAIL,
                    "IncorrectPassword123!"
            );

            assertThrows(
                    BadCredentialsException.class,
                    () -> authenticationService.login(request, response)
            );

            assertEquals(0L, refreshTokenRepository.count());
            assertNull(
                    response.getHeader(HttpHeaders.SET_COOKIE)
            );
        }

        @Test
        public void shouldThrowException_whenEmailIsNotRegistered() {
            assertThrows(
                    BadCredentialsException.class,
                    () -> authenticationService.login(request, response)
            );

            assertEquals(0L, refreshTokenRepository.count());
            assertNull(
                    response.getHeader(HttpHeaders.SET_COOKIE)
            );
        }

        @ParameterizedTest
        @EnumSource(
                value = UserStatus.class,
                names = "ACTIVE",
                mode = EnumSource.Mode.EXCLUDE
        )
        public void shouldThrowException_whenAccountIsNotActive(
                UserStatus status
        ) {
            saveUser(status);

            assertThrows(
                    DisabledException.class,
                    () -> authenticationService.login(request, response)
            );

            assertEquals(0L, refreshTokenRepository.count());
            assertNull(
                    response.getHeader(HttpHeaders.SET_COOKIE)
            );
        }
    }

    @Nested
    class refreshTests {

        @Test
        public void shouldReturnJwt_whenRefreshTokenIsValid() {
            Credentials user = saveUser(UserStatus.ACTIVE);

            String cookieToken = saveRefreshToken(
                    user,
                    Instant.now().plus(14, ChronoUnit.DAYS),
                    false
            );

            RefreshResponse result =
                    authenticationService.refresh(cookieToken);

            assertAccessToken(result, user.getId());

            assertEquals(1L, refreshTokenRepository.count());

            assertFalse(
                    refreshTokenRepository.findAll()
                            .getFirst()
                            .isRevoked()
            );
        }

        @ParameterizedTest
        @NullAndEmptySource
        @ValueSource(strings = {
                "missing-separator",
                "raw-token.",
                ".",
                "raw-token.token-id.extra"
        })
        public void shouldThrowException_whenTokenFormatIsInvalid(
                String token
        ) {
            assertThrows(
                    InvalidRefreshTokenException.class,
                    () -> authenticationService.refresh(token)
            );
        }

        @Test
        public void shouldThrowException_whenTokenIdDoesNotExist() {
            assertThrows(
                    InvalidRefreshTokenException.class,
                    () -> authenticationService.refresh(
                            "raw-token.unknown-token-id"
                    )
            );
        }

        @Test
        public void shouldThrowException_whenRawTokenIsIncorrect() {
            Credentials user = saveUser(UserStatus.ACTIVE);

            String cookieToken = saveRefreshToken(
                    user,
                    Instant.now().plus(14, ChronoUnit.DAYS),
                    false
            );

            String tokenId = cookieToken.split("\\.")[1];

            assertThrows(
                    InvalidRefreshTokenException.class,
                    () -> authenticationService.refresh(
                            "incorrect-raw-token." + tokenId
                    )
            );

            assertFalse(
                    refreshTokenRepository.findAll()
                            .getFirst()
                            .isRevoked()
            );
        }

        @Test
        public void shouldThrowException_whenRefreshTokenIsExpired() {
            Credentials user = saveUser(UserStatus.ACTIVE);

            String cookieToken = saveRefreshToken(
                    user,
                    Instant.now().minus(1, ChronoUnit.MINUTES),
                    false
            );

            assertThrows(
                    InvalidRefreshTokenException.class,
                    () -> authenticationService.refresh(cookieToken)
            );
        }

        @Test
        public void shouldThrowException_whenRefreshTokenIsRevoked() {
            Credentials user = saveUser(UserStatus.ACTIVE);

            String cookieToken = saveRefreshToken(
                    user,
                    Instant.now().plus(14, ChronoUnit.DAYS),
                    true
            );

            assertThrows(
                    InvalidRefreshTokenException.class,
                    () -> authenticationService.refresh(cookieToken)
            );
        }

        @ParameterizedTest
        @EnumSource(
                value = UserStatus.class,
                names = "ACTIVE",
                mode = EnumSource.Mode.EXCLUDE
        )
        public void shouldRejectRefresh_whenAccountBecomesInactive(
                UserStatus status
        ) {
            Credentials user = saveUser(UserStatus.ACTIVE);

            String cookieToken = saveRefreshToken(
                    user,
                    Instant.now().plus(14, ChronoUnit.DAYS),
                    false
            );

            // Simulate a status change after token issuance.
            user.setStatus(status);
            userRepository.saveAndFlush(user);

            InvalidAccountStatusException exception = assertThrows(
                    InvalidAccountStatusException.class,
                    () -> authenticationService.refresh(cookieToken)
            );

            assertEquals(
                    "Your account is not active.",
                    exception.getMessage()
            );

            RefreshToken persistedToken =
                    refreshTokenRepository.findAll().getFirst();

            assertAll(
                    () -> assertFalse(
                            persistedToken.isRevoked()
                    ),
                    () -> assertTrue(
                            persistedToken.getExpiresAt()
                                    .isAfter(Instant.now())
                    ),
                    () -> assertEquals(
                            status,
                            findUser().getStatus()
                    )
            );
        }
    }

    @Nested
    class changePasswordTests {

        PasswordChangeRequest request;

        @BeforeEach
        public void setUp() {
            request = new PasswordChangeRequest(
                    PASSWORD,
                    NEW_PASSWORD,
                    NEW_PASSWORD
            );
        }

        @Test
        public void shouldPersistNewPassword_whenRequestIsValid() {
            Credentials user = saveUser(UserStatus.ACTIVE);

            authenticationService.changePassword(
                    request,
                    user.getId()
            );

            Credentials persistedUser = findUser();

            assertAll(
                    () -> assertNotEquals(
                            NEW_PASSWORD,
                            persistedUser.getPassword()
                    ),
                    () -> assertTrue(
                            passwordEncoder.matches(
                                    NEW_PASSWORD,
                                    persistedUser.getPassword()
                            )
                    ),
                    () -> assertFalse(
                            passwordEncoder.matches(
                                    PASSWORD,
                                    persistedUser.getPassword()
                            )
                    ),
                    () -> assertEquals(
                            UserStatus.ACTIVE,
                            persistedUser.getStatus()
                    )
            );

            // Confirm login uses the newly persisted password.
            RefreshResponse result = authenticationService.login(
                    new LoginRequest(EMAIL, NEW_PASSWORD),
                    new MockHttpServletResponse()
            );

            assertAccessToken(result, user.getId());

            assertThrows(
                    BadCredentialsException.class,
                    () -> authenticationService.login(
                            new LoginRequest(EMAIL, PASSWORD),
                            new MockHttpServletResponse()
                    )
            );
        }

        @Test
        public void shouldNotChangePassword_whenConfirmationDoesNotMatch() {
            Credentials user = saveUser(UserStatus.ACTIVE);

            request = new PasswordChangeRequest(
                    PASSWORD,
                    NEW_PASSWORD,
                    "DifferentPassword123!"
            );

            assertThrows(
                    IncorrectPasswordException.class,
                    () -> authenticationService.changePassword(
                            request,
                            user.getId()
                    )
            );

            assertEquals(
                    user.getPassword(),
                    findUser().getPassword()
            );
        }

        @Test
        public void shouldNotChangePassword_whenOldPasswordIsIncorrect() {
            Credentials user = saveUser(UserStatus.ACTIVE);

            request = new PasswordChangeRequest(
                    "IncorrectOldPassword123!",
                    NEW_PASSWORD,
                    NEW_PASSWORD
            );

            assertThrows(
                    IncorrectPasswordException.class,
                    () -> authenticationService.changePassword(
                            request,
                            user.getId()
                    )
            );

            assertEquals(
                    user.getPassword(),
                    findUser().getPassword()
            );
        }

        @Test
        public void shouldThrowException_whenUserDoesNotExist() {
            assertThrows(
                    UserIdNotFoundException.class,
                    () -> authenticationService.changePassword(
                            request,
                            Long.MAX_VALUE
                    )
            );

            assertEquals(0L, userRepository.count());
        }
    }

    @Nested
    class logoutTests {

        @Test
        public void shouldClearCookieAndRevokeAllTokens_whenTokenIsProvided() {
            Credentials user = saveUser(UserStatus.ACTIVE);

            String firstCookieToken = saveRefreshToken(
                    user,
                    Instant.now().plus(14, ChronoUnit.DAYS),
                    false
            );

            String secondCookieToken = saveRefreshToken(
                    user,
                    Instant.now().plus(14, ChronoUnit.DAYS),
                    false
            );

            MockHttpServletResponse response =
                    new MockHttpServletResponse();

            authenticationService.logout(
                    firstCookieToken,
                    response
            );

            List<RefreshToken> tokens =
                    refreshTokenRepository.findAll();

            assertEquals(2, tokens.size());

            assertTrue(
                    tokens.stream().allMatch(RefreshToken::isRevoked)
            );

            assertCookieCleared(response);

            assertThrows(
                    InvalidRefreshTokenException.class,
                    () -> authenticationService.refresh(firstCookieToken)
            );

            assertThrows(
                    InvalidRefreshTokenException.class,
                    () -> authenticationService.refresh(secondCookieToken)
            );
        }

        @Test
        public void shouldNotRevokeOtherUsersTokens_whenUserLogsOut() {
            Credentials firstUser = saveUser(UserStatus.ACTIVE);

            String firstCookieToken = saveRefreshToken(
                    firstUser,
                    Instant.now().plus(14, ChronoUnit.DAYS),
                    false
            );

            Credentials secondUser =
                    new Credentials("another-user@example.com");

            secondUser.setRole(Role.USER);
            secondUser.setStatus(UserStatus.ACTIVE);
            secondUser.setPassword(passwordEncoder.encode(PASSWORD));

            secondUser = userRepository.saveAndFlush(secondUser);

            String secondCookieToken = saveRefreshToken(
                    secondUser,
                    Instant.now().plus(14, ChronoUnit.DAYS),
                    false
            );

            authenticationService.logout(
                    firstCookieToken,
                    new MockHttpServletResponse()
            );

            String firstTokenId = firstCookieToken.split("\\.")[1];
            String secondTokenId = secondCookieToken.split("\\.")[1];

            List<RefreshToken> tokens =
                    refreshTokenRepository.findAll();

            RefreshToken firstToken = tokens.stream()
                    .filter(token ->
                            token.getTokenId().equals(firstTokenId))
                    .findFirst()
                    .orElseThrow();

            RefreshToken secondToken = tokens.stream()
                    .filter(token ->
                            token.getTokenId().equals(secondTokenId))
                    .findFirst()
                    .orElseThrow();

            assertAll(
                    () -> assertTrue(firstToken.isRevoked()),
                    () -> assertFalse(secondToken.isRevoked())
            );
        }

        @Test
        public void shouldClearCookieWithoutRevokingTokens_whenCookieIsNull() {
            Credentials user = saveUser(UserStatus.ACTIVE);

            saveRefreshToken(
                    user,
                    Instant.now().plus(14, ChronoUnit.DAYS),
                    false
            );

            MockHttpServletResponse response =
                    new MockHttpServletResponse();

            assertDoesNotThrow(
                    () -> authenticationService.logout(null, response)
            );

            assertFalse(
                    refreshTokenRepository.findAll()
                            .getFirst()
                            .isRevoked()
            );

            assertCookieCleared(response);
        }

        @Test
        public void shouldClearCookieWithoutThrowing_whenTokenIsMalformed() {
            Credentials user = saveUser(UserStatus.ACTIVE);

            saveRefreshToken(
                    user,
                    Instant.now().plus(14, ChronoUnit.DAYS),
                    false
            );

            MockHttpServletResponse response =
                    new MockHttpServletResponse();

            assertDoesNotThrow(
                    () -> authenticationService.logout(
                            "malformed-token",
                            response
                    )
            );

            assertFalse(
                    refreshTokenRepository.findAll()
                            .getFirst()
                            .isRevoked()
            );

            assertCookieCleared(response);
        }
    }
}