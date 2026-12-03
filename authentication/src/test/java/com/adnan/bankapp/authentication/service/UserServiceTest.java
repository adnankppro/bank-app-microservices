package com.adnan.bankapp.authentication.service;

import com.adnan.bankapp.authentication.entity.Credentials;
import com.adnan.bankapp.authentication.enums.Role;
import com.adnan.bankapp.authentication.exception.InvalidAccountStatusException;
import com.adnan.bankapp.authentication.feign.service.ProfileClientService;
import com.adnan.bankapp.authentication.kafka.producer.CreateBankAccountEventProducer;
import com.adnan.bankapp.authentication.kafka.producer.UserApprovedEventProducer;
import com.adnan.bankapp.authentication.kafka.producer.UserRejectedEventProducer;
import com.adnan.bankapp.authentication.repository.UserRepository;
import com.bankapp.common.dto.ProfileResponse;
import com.bankapp.common.enums.UserStatus;
import com.bankapp.common.event.CreateBankAccountEvent;
import com.bankapp.common.exception.UserIdNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;



@ExtendWith(MockitoExtension.class)
public class UserServiceTest {

    @Mock
    UserRepository userRepository;

    @Mock
    ProfileClientService profileClientService;

    @Mock
    UserApprovedEventProducer userApprovedEventProducer;

    @Mock
    UserRejectedEventProducer userRejectedEventProducer;

    @Mock
    CreateBankAccountEventProducer createBankAccountEventProducer;

    @Mock
    ProfileResponse profileResponse;

    @InjectMocks
    UserService userService;

    private static final Long USER_ID = 10L;
    private static final String EMAIL = "adnankppro@gmail.com";

    private Credentials createUser(UserStatus status) {
        Credentials user = new Credentials(EMAIL);
        user.setId(USER_ID);
        user.setRole(Role.USER);
        user.setStatus(status);
        return user;
    }

    @Nested
    class approveTests {

        Credentials user;

        @BeforeEach
        public void setUp() {
            user = createUser(UserStatus.PENDING_ADMIN_VERIFICATION);
        }

        @Test
        public void shouldThrowException_whenUserDoesNotExist() {
            when(userRepository.getByIdForUpdate(USER_ID))
                    .thenReturn(Optional.empty());

            assertThrows(
                    UserIdNotFoundException.class,
                    () -> userService.approve(USER_ID)
            );

            verifyNoInteractions(
                    profileClientService,
                    userApprovedEventProducer,
                    userRejectedEventProducer,
                    createBankAccountEventProducer
            );
        }

        @ParameterizedTest
        @EnumSource(
                value = UserStatus.class,
                names = {"ACTIVE", "PENDING_PASSWORD_GENERATION"}
        )
        public void shouldThrowException_whenUserIsAlreadyApproved(
                UserStatus status
        ) {
            user.setStatus(status);

            when(userRepository.getByIdForUpdate(USER_ID))
                    .thenReturn(Optional.of(user));

            InvalidAccountStatusException exception = assertThrows(
                    InvalidAccountStatusException.class,
                    () -> userService.approve(USER_ID)
            );

            assertAll(
                    () -> assertEquals(
                            "Account is already approved",
                            exception.getMessage()
                    ),
                    () -> assertEquals(status, user.getStatus())
            );

            verifyNoInteractions(
                    profileClientService,
                    userApprovedEventProducer,
                    userRejectedEventProducer,
                    createBankAccountEventProducer
            );
        }

        @ParameterizedTest
        @EnumSource(
                value = UserStatus.class,
                names = {
                        "ACTIVE",
                        "PENDING_PASSWORD_GENERATION",
                        "PENDING_ADMIN_VERIFICATION"
                },
                mode = EnumSource.Mode.EXCLUDE
        )
        public void shouldThrowException_whenAccountStatusIsInvalid(
                UserStatus status
        ) {
            user.setStatus(status);

            when(userRepository.getByIdForUpdate(USER_ID))
                    .thenReturn(Optional.of(user));

            InvalidAccountStatusException exception = assertThrows(
                    InvalidAccountStatusException.class,
                    () -> userService.approve(USER_ID)
            );

            assertAll(
                    () -> assertEquals(
                            "Invalid account status",
                            exception.getMessage()
                    ),
                    () -> assertEquals(status, user.getStatus())
            );

            verifyNoInteractions(
                    profileClientService,
                    userApprovedEventProducer,
                    userRejectedEventProducer,
                    createBankAccountEventProducer
            );
        }

        @Test
        public void shouldThrowException_whenProfileRetrievalFails() {
            when(userRepository.getByIdForUpdate(USER_ID))
                    .thenReturn(Optional.of(user));

            RuntimeException exception =
                    new RuntimeException("Profile service unavailable");

            when(profileClientService.getById(USER_ID))
                    .thenThrow(exception);

            RuntimeException actual = assertThrows(
                    RuntimeException.class,
                    () -> userService.approve(USER_ID)
            );

            assertSame(exception, actual);

            verifyNoInteractions(
                    userApprovedEventProducer,
                    userRejectedEventProducer,
                    createBankAccountEventProducer
            );
        }

        @Test
        public void shouldThrowException_whenApprovalEventPublishingFails() {
            when(userRepository.getByIdForUpdate(USER_ID))
                    .thenReturn(Optional.of(user));
            when(profileClientService.getById(USER_ID))
                    .thenReturn(profileResponse);

            RuntimeException exception =
                    new RuntimeException("Approval event publishing failed");

            doThrow(exception)
                    .when(userApprovedEventProducer)
                    .publish(EMAIL, USER_ID);

            RuntimeException actual = assertThrows(
                    RuntimeException.class,
                    () -> userService.approve(USER_ID)
            );

            assertSame(exception, actual);

            verifyNoInteractions(
                    createBankAccountEventProducer,
                    userRejectedEventProducer
            );
        }

        @Test
        public void shouldThrowException_whenBankAccountEventPublishingFails() {
            when(userRepository.getByIdForUpdate(USER_ID))
                    .thenReturn(Optional.of(user));
            when(profileClientService.getById(USER_ID))
                    .thenReturn(profileResponse);
            when(profileResponse.name()).thenReturn("Adnan");
            when(profileResponse.branchCode()).thenReturn("BR001");

            RuntimeException exception =
                    new RuntimeException("Bank account event publishing failed");

            doThrow(exception)
                    .when(createBankAccountEventProducer)
                    .publish(any(CreateBankAccountEvent.class));

            RuntimeException actual = assertThrows(
                    RuntimeException.class,
                    () -> userService.approve(USER_ID)
            );

            assertSame(exception, actual);

            // The approval event has already been published
            // before the second producer fails.
            verify(userApprovedEventProducer).publish(EMAIL, USER_ID);
            verifyNoInteractions(userRejectedEventProducer);
        }

        @Test
        public void shouldApproveUser_whenAccountIsPendingVerification() {
            when(userRepository.getByIdForUpdate(USER_ID))
                    .thenReturn(Optional.of(user));
            when(profileClientService.getById(USER_ID))
                    .thenReturn(profileResponse);
            when(profileResponse.name()).thenReturn("Adnan");
            when(profileResponse.branchCode()).thenReturn("BR001");

            assertDoesNotThrow(() -> userService.approve(USER_ID));

            assertEquals(
                    UserStatus.PENDING_PASSWORD_GENERATION,
                    user.getStatus()
            );

            verify(userRepository).getByIdForUpdate(USER_ID);
            verify(profileClientService).getById(USER_ID);
            verify(userApprovedEventProducer).publish(EMAIL, USER_ID);

            verify(createBankAccountEventProducer).publish(
                    refEq(new CreateBankAccountEvent(
                            USER_ID,
                            "Adnan",
                            "adnan@example.com",
                            1L,
                            "BR001"
                    ))
            );

            verifyNoInteractions(userRejectedEventProducer);
        }
    }

    @Nested
    class rejectTests {

        Credentials user;

        @BeforeEach
        public void setUp() {
            user = createUser(UserStatus.PENDING_ADMIN_VERIFICATION);
        }

        @Test
        public void shouldThrowException_whenUserDoesNotExist() {
            when(userRepository.getByIdForUpdate(USER_ID))
                    .thenReturn(Optional.empty());

            assertThrows(
                    UserIdNotFoundException.class,
                    () -> userService.reject(USER_ID)
            );

            verifyNoInteractions(
                    profileClientService,
                    userApprovedEventProducer,
                    userRejectedEventProducer,
                    createBankAccountEventProducer
            );
        }

        @ParameterizedTest
        @EnumSource(
                value = UserStatus.class,
                names = "PENDING_ADMIN_VERIFICATION",
                mode = EnumSource.Mode.EXCLUDE
        )
        public void shouldThrowException_whenAccountStatusIsInvalid(
                UserStatus status
        ) {
            user.setStatus(status);

            when(userRepository.getByIdForUpdate(USER_ID))
                    .thenReturn(Optional.of(user));

            assertThrows(
                    InvalidAccountStatusException.class,
                    () -> userService.reject(USER_ID)
            );

            assertEquals(status, user.getStatus());

            verifyNoInteractions(
                    profileClientService,
                    userApprovedEventProducer,
                    userRejectedEventProducer,
                    createBankAccountEventProducer
            );
        }

        @Test
        public void shouldThrowException_whenRejectionEventPublishingFails() {
            when(userRepository.getByIdForUpdate(USER_ID))
                    .thenReturn(Optional.of(user));

            RuntimeException exception =
                    new RuntimeException("Rejection event publishing failed");

            doThrow(exception)
                    .when(userRejectedEventProducer)
                    .publish(EMAIL, USER_ID);

            RuntimeException actual = assertThrows(
                    RuntimeException.class,
                    () -> userService.reject(USER_ID)
            );

            assertSame(exception, actual);

            verifyNoInteractions(
                    profileClientService,
                    userApprovedEventProducer,
                    createBankAccountEventProducer
            );
        }

        @Test
        public void shouldRejectUser_whenAccountIsPendingVerification() {
            when(userRepository.getByIdForUpdate(USER_ID))
                    .thenReturn(Optional.of(user));

            assertDoesNotThrow(() -> userService.reject(USER_ID));

            assertEquals(UserStatus.REJECTED, user.getStatus());

            verify(userRepository).getByIdForUpdate(USER_ID);
            verify(userRejectedEventProducer).publish(EMAIL, USER_ID);

            verifyNoInteractions(
                    profileClientService,
                    userApprovedEventProducer,
                    createBankAccountEventProducer
            );
        }
    }
}
