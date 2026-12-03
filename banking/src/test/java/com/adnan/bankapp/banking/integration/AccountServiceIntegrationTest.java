package com.adnan.bankapp.banking.integration;

import com.adnan.bankapp.banking.account.dto.*;
import com.adnan.bankapp.banking.account.entity.AccountType;
import com.adnan.bankapp.banking.account.entity.BankAccount;
import com.adnan.bankapp.banking.account.enums.AccountStatus;
import com.adnan.bankapp.banking.account.repository.AccountRepository;
import com.adnan.bankapp.banking.account.repository.AccountTypeRepository;
import com.adnan.bankapp.banking.account.service.AccountService;
import com.adnan.bankapp.banking.exception.IncorrectPinException;
import com.adnan.bankapp.banking.exception.InvalidAccountNumberException;
import com.adnan.bankapp.banking.exception.PinValidationLimitExceededException;
import com.adnan.bankapp.banking.feign.service.BranchClientService;
import com.adnan.bankapp.banking.integration.config
        .AccountIntegrationTestConfiguration;

import com.adnan.bankapp.banking.transaction.repository.TransactionRepository;
import com.bankapp.common.dto.CreateBankAccountRequest;
import com.bankapp.common.exception.InvalidRequestException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;


@SpringBootTest(
        classes = AccountIntegrationTestConfiguration.class,
        properties = {
                "spring.config.location="
                        + "classpath:/application-account-test.yml"
        }
)
public class AccountServiceIntegrationTest {

    @Autowired
    AccountService accountService;

    @Autowired
    AccountRepository accountRepository;

    @Autowired
    AccountTypeRepository accountTypeRepository;

    @Autowired
    TransactionRepository transactionRepository;

    @Autowired
    StringRedisTemplate stringRedisTemplate;

    @Autowired
    PasswordEncoder passwordEncoder;

    @Autowired
    PlatformTransactionManager transactionManager;

    @MockitoBean
    BranchClientService branchClientService;

    private static final Long USER_ID = 10L;
    private static final Long OTHER_USER_ID = 20L;

    private static final String ACCOUNT_NUMBER = "1000000001";
    private static final String SECOND_ACCOUNT_NUMBER = "2000000001";
    private static final String MISSING_ACCOUNT_NUMBER = "9999999999";

    private static final String PIN = "1234";
    private static final String NEW_PIN = "5678";
    private static final String WRONG_PIN = "9999";

    private static final String BRANCH_CODE = "BR001";

    private static final String FAILED_PIN_KEY =
            "failed:pin:validation:attempt:" + ACCOUNT_NUMBER;

    AccountType accountType;
    TransactionTemplate transactionTemplate;

    @BeforeEach
    public void setUp() {
        transactionRepository.deleteAllInBatch();
        accountRepository.deleteAllInBatch();
        accountTypeRepository.deleteAllInBatch();

        stringRedisTemplate.delete(FAILED_PIN_KEY);

        transactionTemplate =
                new TransactionTemplate(transactionManager);

        accountType = saveAccountType("SAVINGS");
    }

    private AccountType saveAccountType(String name) {
        AccountType type = new AccountType();
        type.setAccountTypeName(name);

        type.setDailySendTransactionAmountLimit(
                new BigDecimal("200000")
        );
        type.setDailySendTransactionCountLimit(10L);

        type.setDailyReceiveTransactionAmountLimit(
                new BigDecimal("300000")
        );
        type.setDailyReceiveTransactionCountLimit(20L);

        type.setMaxSendTransactionAmount(
                new BigDecimal("50000")
        );

        return accountTypeRepository.saveAndFlush(type);
    }

    private BankAccount saveAccount(
            String accountNumber,
            Long userId,
            AccountType type,
            AccountStatus status,
            String balance
    ) {
        BankAccount account = new BankAccount();
        account.setAccountNumber(accountNumber);
        account.setUserId(userId);
        account.setAccountHolderName("Adnan");
        account.setAccountType(type);
        account.setBranchCode(BRANCH_CODE);
        account.setBalance(new BigDecimal(balance));
        account.setStatus(status);

        if (status != AccountStatus.PENDING_PIN_GENERATION) {
            account.setPin(passwordEncoder.encode(PIN));
        }

        return accountRepository.saveAndFlush(account);
    }

    private BankAccount saveAccount(AccountStatus status) {
        return saveAccount(
                ACCOUNT_NUMBER,
                USER_ID,
                accountType,
                status,
                "1000"
        );
    }

    private BankAccount findAccount() {
        return accountRepository.findByAccountNumber(ACCOUNT_NUMBER)
                .orElseThrow();
    }

    private CreateBankAccountRequest createAccountRequest(
            Long userId,
            Long accountTypeId
    ) {
        return new CreateBankAccountRequest(
                userId,
                "Adnan",
                "adnan@example.com",
                accountTypeId,
                BRANCH_CODE
        );
    }

    private ChangePinRequest validChangePinRequest() {
        return new ChangePinRequest(
                ACCOUNT_NUMBER,
                PIN,
                NEW_PIN,
                NEW_PIN
        );
    }

    private void assertMoney(String expected, BigDecimal actual) {
        assertNotNull(actual);

        assertEquals(
                0,
                new BigDecimal(expected).compareTo(actual),
                "Unexpected monetary value"
        );
    }

    private void assertPinUnchanged(BankAccount original) {
        BankAccount persisted = findAccount();

        assertAll(
                () -> assertEquals(
                        original.getPin(),
                        persisted.getPin()
                ),
                () -> assertEquals(
                        original.getStatus(),
                        persisted.getStatus()
                )
        );
    }

    private void assertDetails(
            AccountDetailsResponse response,
            BankAccount account
    ) {
        assertAll(
                () -> assertEquals(
                        account.getAccountNumber(),
                        response.accountNumber()
                ),
                () -> assertEquals(
                        account.getBranchCode(),
                        response.branchCode()
                ),
                () -> assertEquals(
                        account.getUserId(),
                        response.userId()
                ),
                () -> assertEquals(
                        0,
                        account.getBalance().compareTo(response.balance())
                )
        );
    }

    @Nested
    class createTests {

        @Test
        public void shouldPersistAccount_whenRequestIsValid() {
            CreateBankAccountRequest request = createAccountRequest(
                    USER_ID,
                    accountType.getId()
            );

            accountService.create(request);

            assertEquals(1L, accountRepository.count());

            BankAccount saved =
                    accountRepository.findAll().getFirst();

            assertAll(
                    () -> assertNotNull(saved.getId()),
                    () -> assertTrue(
                            saved.getAccountNumber().matches("\\d{10}")
                    ),
                    () -> assertEquals(
                            USER_ID,
                            saved.getUserId()
                    ),
                    () -> assertEquals(
                            request.accountHolderName(),
                            saved.getAccountHolderName()
                    ),
                    () -> assertEquals(
                            BRANCH_CODE,
                            saved.getBranchCode()
                    ),
                    () -> assertEquals(
                            accountType.getId(),
                            saved.getAccountType().getId()
                    ),
                    () -> assertEquals(
                            AccountStatus.PENDING_PIN_GENERATION,
                            saved.getStatus()
                    ),
                    () -> assertNull(saved.getPin())
            );

            assertMoney("0", saved.getBalance());

            verify(branchClientService).exists(BRANCH_CODE);
        }

        @Test
        public void shouldRejectCreation_whenUserAlreadyHasAccountOfSameType() {
            BankAccount original =
                    saveAccount(AccountStatus.ACTIVE);

            assertThrows(
                    InvalidRequestException.class,
                    () -> accountService.create(
                            createAccountRequest(
                                    USER_ID,
                                    accountType.getId()
                            )
                    )
            );

            assertEquals(1L, accountRepository.count());
            assertEquals(original.getId(), findAccount().getId());

            verifyNoInteractions(branchClientService);
        }

        @Test
        public void shouldAllowCreation_whenSameUserRequestsDifferentType() {
            saveAccount(AccountStatus.ACTIVE);

            AccountType otherType = saveAccountType("CURRENT");

            accountService.create(
                    createAccountRequest(USER_ID, otherType.getId())
            );

            assertEquals(2L, accountRepository.count());

            assertTrue(
                    accountRepository.existsByUserIdAndAccountTypeId(
                            USER_ID,
                            accountType.getId()
                    )
            );

            assertTrue(
                    accountRepository.existsByUserIdAndAccountTypeId(
                            USER_ID,
                            otherType.getId()
                    )
            );
        }

        @Test
        public void shouldAllowDifferentUserToCreateSameAccountType() {
            saveAccount(AccountStatus.ACTIVE);

            accountService.create(
                    createAccountRequest(
                            OTHER_USER_ID,
                            accountType.getId()
                    )
            );

            assertEquals(2L, accountRepository.count());

            assertTrue(
                    accountRepository.existsByUserIdAndAccountTypeId(
                            OTHER_USER_ID,
                            accountType.getId()
                    )
            );

            List<String> numbers = accountRepository.findAll()
                    .stream()
                    .map(BankAccount::getAccountNumber)
                    .toList();

            assertEquals(2L, numbers.stream().distinct().count());
        }

        @Test
        public void shouldRejectCreation_whenAccountTypeDoesNotExist() {
            assertThrows(
                    InvalidRequestException.class,
                    () -> accountService.create(
                            createAccountRequest(
                                    USER_ID,
                                    Long.MAX_VALUE
                            )
                    )
            );

            assertEquals(0L, accountRepository.count());

            verifyNoInteractions(branchClientService);
        }

        @Test
        public void shouldNotPersistAccount_whenBranchValidationFails() {
            RuntimeException exception =
                    new RuntimeException("Branch not found");

            doThrow(exception)
                    .when(branchClientService)
                    .exists(BRANCH_CODE);

            RuntimeException actual = assertThrows(
                    RuntimeException.class,
                    () -> accountService.create(
                            createAccountRequest(
                                    USER_ID,
                                    accountType.getId()
                            )
                    )
            );

            assertSame(exception, actual);
            assertEquals(0L, accountRepository.count());
        }
    }

    @Nested
    class getAllAccountsTests {

        @Test
        public void shouldReturnEmptyPage_whenNoAccountsExist() {
            Page<AccountDetailsResponse> result =
                    accountService.getAllAccounts(
                            PageRequest.of(0, 10)
                    );

            assertTrue(result.isEmpty());
            assertEquals(0L, result.getTotalElements());
        }

        @Test
        public void shouldMapAccountsAndApplyPaginationAndSorting() {
            BankAccount first = saveAccount(AccountStatus.ACTIVE);

            BankAccount second = saveAccount(
                    SECOND_ACCOUNT_NUMBER,
                    OTHER_USER_ID,
                    accountType,
                    AccountStatus.ACTIVE,
                    "2500"
            );

            Page<AccountDetailsResponse> firstPage =
                    accountService.getAllAccounts(
                            PageRequest.of(
                                    0,
                                    1,
                                    Sort.by("accountNumber").ascending()
                            )
                    );

            Page<AccountDetailsResponse> secondPage =
                    accountService.getAllAccounts(
                            PageRequest.of(
                                    1,
                                    1,
                                    Sort.by("accountNumber").ascending()
                            )
                    );

            assertAll(
                    () -> assertEquals(
                            2L,
                            firstPage.getTotalElements()
                    ),
                    () -> assertEquals(
                            2,
                            firstPage.getTotalPages()
                    ),
                    () -> assertTrue(firstPage.hasNext()),
                    () -> assertFalse(secondPage.hasNext())
            );

            assertDetails(firstPage.getContent().getFirst(), first);
            assertDetails(secondPage.getContent().getFirst(), second);
        }
    }

    @Nested
    class getAccountDetailsTests {

        @Test
        public void shouldReturnMappedDetails_whenAccountExists() {
            BankAccount account = saveAccount(AccountStatus.ACTIVE);

            AccountDetailsResponse result =
                    accountService.getAccountDetailsByAccountNumber(
                            ACCOUNT_NUMBER
                    );

            assertDetails(result, account);
        }

        @Test
        public void shouldThrowException_whenAccountDoesNotExist() {
            assertThrows(
                    InvalidAccountNumberException.class,
                    () -> accountService.getAccountDetailsByAccountNumber(
                            MISSING_ACCOUNT_NUMBER
                    )
            );
        }
    }

    @Nested
    class getBalanceTests {

        @Test
        public void shouldReturnBalance_whenAccountBelongsToUser() {
            saveAccount(AccountStatus.ACTIVE);

            BalanceResponse result = accountService.getBalance(
                    ACCOUNT_NUMBER,
                    USER_ID
            );

            assertEquals(ACCOUNT_NUMBER, result.accountNumber());
            assertMoney("1000", result.balance());
        }

        @Test
        public void shouldThrowException_whenAccountBelongsToAnotherUser() {
            saveAccount(AccountStatus.ACTIVE);

            assertThrows(
                    InvalidRequestException.class,
                    () -> accountService.getBalance(
                            ACCOUNT_NUMBER,
                            OTHER_USER_ID
                    )
            );
        }

        @Test
        public void shouldThrowException_whenAccountDoesNotExist() {
            assertThrows(
                    InvalidRequestException.class,
                    () -> accountService.getBalance(
                            MISSING_ACCOUNT_NUMBER,
                            USER_ID
                    )
            );
        }
    }

    @Nested
    class setPinTests {

        PinGenerationRequest request;

        @BeforeEach
        public void setUp() {
            request = new PinGenerationRequest(
                    ACCOUNT_NUMBER,
                    PIN,
                    PIN
            );
        }

        @Test
        public void shouldPersistEncodedPinAndActivateAccount_whenRequestIsValid() {
            saveAccount(AccountStatus.PENDING_PIN_GENERATION);

            accountService.setPin(request, USER_ID);

            BankAccount persisted = findAccount();

            assertAll(
                    () -> assertEquals(
                            AccountStatus.ACTIVE,
                            persisted.getStatus()
                    ),
                    () -> assertNotEquals(
                            PIN,
                            persisted.getPin()
                    ),
                    () -> assertTrue(
                            passwordEncoder.matches(
                                    PIN,
                                    persisted.getPin()
                            )
                    )
            );

            assertMoney("1000", persisted.getBalance());
        }

        @Test
        public void shouldNotChangeAccount_whenPinsDoNotMatch() {
            BankAccount original =
                    saveAccount(AccountStatus.PENDING_PIN_GENERATION);

            request = new PinGenerationRequest(
                    ACCOUNT_NUMBER,
                    PIN,
                    NEW_PIN
            );

            assertThrows(
                    IncorrectPinException.class,
                    () -> accountService.setPin(request, USER_ID)
            );

            assertPinUnchanged(original);
        }

        @Test
        public void shouldNotChangeAccount_whenUserDoesNotOwnAccount() {
            BankAccount original =
                    saveAccount(AccountStatus.PENDING_PIN_GENERATION);

            assertThrows(
                    InvalidRequestException.class,
                    () -> accountService.setPin(
                            request,
                            OTHER_USER_ID
                    )
            );

            assertPinUnchanged(original);
        }

        @Test
        public void shouldThrowException_whenAccountDoesNotExist() {
            assertThrows(
                    InvalidRequestException.class,
                    () -> accountService.setPin(request, USER_ID)
            );

            assertEquals(0L, accountRepository.count());
        }

        @ParameterizedTest
        @EnumSource(
                value = AccountStatus.class,
                names = "PENDING_PIN_GENERATION",
                mode = EnumSource.Mode.EXCLUDE
        )
        public void shouldNotChangeAccount_whenStatusIsInvalid(
                AccountStatus status
        ) {
            BankAccount original = saveAccount(status);

            assertThrows(
                    InvalidRequestException.class,
                    () -> accountService.setPin(request, USER_ID)
            );

            assertPinUnchanged(original);
        }
    }

    @Nested
    class changePinTests {

        @Test
        public void shouldPersistNewEncodedPin_whenRequestIsValid() {
            saveAccount(AccountStatus.ACTIVE);

            accountService.changePin(
                    validChangePinRequest(),
                    USER_ID
            );

            BankAccount persisted = findAccount();

            assertAll(
                    () -> assertEquals(
                            AccountStatus.ACTIVE,
                            persisted.getStatus()
                    ),
                    () -> assertNotEquals(
                            NEW_PIN,
                            persisted.getPin()
                    ),
                    () -> assertTrue(
                            passwordEncoder.matches(
                                    NEW_PIN,
                                    persisted.getPin()
                            )
                    ),
                    () -> assertFalse(
                            passwordEncoder.matches(
                                    PIN,
                                    persisted.getPin()
                            )
                    )
            );
        }

        @Test
        public void shouldNotChangePin_whenConfirmationDoesNotMatch() {
            BankAccount original = saveAccount(AccountStatus.ACTIVE);

            ChangePinRequest request = new ChangePinRequest(
                    ACCOUNT_NUMBER,
                    PIN,
                    NEW_PIN,
                    WRONG_PIN
            );

            assertThrows(
                    IncorrectPinException.class,
                    () -> accountService.changePin(request, USER_ID)
            );

            assertPinUnchanged(original);
            assertNull(
                    stringRedisTemplate.opsForValue().get(FAILED_PIN_KEY)
            );
        }

        @Test
        public void shouldNotChangePin_whenUserDoesNotOwnAccount() {
            BankAccount original = saveAccount(AccountStatus.ACTIVE);

            assertThrows(
                    InvalidRequestException.class,
                    () -> accountService.changePin(
                            validChangePinRequest(),
                            OTHER_USER_ID
                    )
            );

            assertPinUnchanged(original);
        }

        @Test
        public void shouldThrowException_whenAccountDoesNotExist() {
            assertThrows(
                    InvalidRequestException.class,
                    () -> accountService.changePin(
                            validChangePinRequest(),
                            USER_ID
                    )
            );
        }

        @ParameterizedTest
        @EnumSource(
                value = AccountStatus.class,
                names = "ACTIVE",
                mode = EnumSource.Mode.EXCLUDE
        )
        public void shouldNotChangePin_whenAccountIsNotActive(
                AccountStatus status
        ) {
            BankAccount original = saveAccount(status);

            assertThrows(
                    InvalidRequestException.class,
                    () -> accountService.changePin(
                            validChangePinRequest(),
                            USER_ID
                    )
            );

            assertPinUnchanged(original);
            assertNull(
                    stringRedisTemplate.opsForValue().get(FAILED_PIN_KEY)
            );
        }

        @Test
        public void shouldTrackFailedAttempt_whenOldPinIsIncorrect() {
            BankAccount original = saveAccount(AccountStatus.ACTIVE);

            ChangePinRequest request = new ChangePinRequest(
                    ACCOUNT_NUMBER,
                    WRONG_PIN,
                    NEW_PIN,
                    NEW_PIN
            );

            assertThrows(
                    IncorrectPinException.class,
                    () -> accountService.changePin(request, USER_ID)
            );

            assertPinUnchanged(original);

            assertEquals(
                    "1",
                    stringRedisTemplate.opsForValue().get(FAILED_PIN_KEY)
            );

            Long ttl = stringRedisTemplate.getExpire(
                    FAILED_PIN_KEY,
                    TimeUnit.SECONDS
            );

            assertNotNull(ttl);
            assertTrue(ttl > 0 && ttl <= 86400);
        }

        @Test
        public void shouldPersistBlocking_whenFifthWrongPinIsEntered() {
            BankAccount original = saveAccount(AccountStatus.ACTIVE);

            ChangePinRequest request = new ChangePinRequest(
                    ACCOUNT_NUMBER,
                    WRONG_PIN,
                    NEW_PIN,
                    NEW_PIN
            );

            for (int attempt = 1; attempt <= 4; attempt++) {
                assertThrows(
                        IncorrectPinException.class,
                        () -> accountService.changePin(request, USER_ID)
                );

                assertEquals(
                        String.valueOf(attempt),
                        stringRedisTemplate.opsForValue().get(
                                FAILED_PIN_KEY
                        )
                );

                assertEquals(
                        AccountStatus.ACTIVE,
                        findAccount().getStatus()
                );
            }

            assertThrows(
                    PinValidationLimitExceededException.class,
                    () -> accountService.changePin(request, USER_ID)
            );

            BankAccount persisted = findAccount();

            assertAll(
                    () -> assertEquals(
                            AccountStatus.BLOCKED,
                            persisted.getStatus()
                    ),
                    () -> assertEquals(
                            original.getPin(),
                            persisted.getPin()
                    ),
                    () -> assertNull(
                            stringRedisTemplate.opsForValue().get(
                                    FAILED_PIN_KEY
                            )
                    )
            );

            assertMoney("1000", persisted.getBalance());
        }

        @Test
        public void shouldBlockAccount_whenStoredAttemptCountIsAlreadyFive() {
            BankAccount original = saveAccount(AccountStatus.ACTIVE);

            stringRedisTemplate.opsForValue().set(
                    FAILED_PIN_KEY,
                    "5"
            );

            assertThrows(
                    PinValidationLimitExceededException.class,
                    () -> accountService.changePin(
                            validChangePinRequest(),
                            USER_ID
                    )
            );

            BankAccount persisted = findAccount();

            assertEquals(
                    AccountStatus.BLOCKED,
                    persisted.getStatus()
            );

            assertEquals(original.getPin(), persisted.getPin());

            assertNull(
                    stringRedisTemplate.opsForValue().get(FAILED_PIN_KEY)
            );
        }

        @Test
        public void shouldClearPreviousAttempts_whenOldPinIsCorrect() {
            saveAccount(AccountStatus.ACTIVE);

            stringRedisTemplate.opsForValue().set(
                    FAILED_PIN_KEY,
                    "3"
            );

            accountService.changePin(
                    validChangePinRequest(),
                    USER_ID
            );

            assertNull(
                    stringRedisTemplate.opsForValue().get(FAILED_PIN_KEY)
            );

            assertTrue(
                    passwordEncoder.matches(
                            NEW_PIN,
                            findAccount().getPin()
                    )
            );
        }
    }

    @Nested
    class lockedLookupTests {

        @Test
        public void shouldReturnAccount_whenAccountAndUserMatch() {
            BankAccount original = saveAccount(AccountStatus.ACTIVE);

            transactionTemplate.executeWithoutResult(status -> {
                BankAccount result =
                        accountService
                                .getBankAccountByAccountNumberAndUserIdForUpdate(
                                        ACCOUNT_NUMBER,
                                        USER_ID
                                );

                assertEquals(original.getId(), result.getId());
                assertEquals(USER_ID, result.getUserId());
                assertEquals(
                        ACCOUNT_NUMBER,
                        result.getAccountNumber()
                );
            });
        }

        @Test
        public void shouldRejectOwnedLookup_whenUserDoesNotOwnAccount() {
            saveAccount(AccountStatus.ACTIVE);

            assertThrows(
                    InvalidAccountNumberException.class,
                    () -> transactionTemplate.executeWithoutResult(
                            status ->
                                    accountService
                                            .getBankAccountByAccountNumberAndUserIdForUpdate(
                                                    ACCOUNT_NUMBER,
                                                    OTHER_USER_ID
                                            )
                    )
            );
        }

        @Test
        public void shouldRejectOwnedLookup_whenAccountDoesNotExist() {
            assertThrows(
                    InvalidAccountNumberException.class,
                    () -> transactionTemplate.executeWithoutResult(
                            status ->
                                    accountService
                                            .getBankAccountByAccountNumberAndUserIdForUpdate(
                                                    MISSING_ACCOUNT_NUMBER,
                                                    USER_ID
                                            )
                    )
            );
        }

        @Test
        public void shouldReturnAccount_whenAccountNumberExists() {
            BankAccount original = saveAccount(AccountStatus.ACTIVE);

            transactionTemplate.executeWithoutResult(status -> {
                BankAccount result =
                        accountService.getBankAccountByAccountNumberForUpdate(
                                ACCOUNT_NUMBER
                        );

                assertEquals(original.getId(), result.getId());
                assertEquals(
                        ACCOUNT_NUMBER,
                        result.getAccountNumber()
                );
            });
        }

        @Test
        public void shouldRejectLookup_whenAccountNumberDoesNotExist() {
            assertThrows(
                    InvalidAccountNumberException.class,
                    () -> transactionTemplate.executeWithoutResult(
                            status ->
                                    accountService
                                            .getBankAccountByAccountNumberForUpdate(
                                                    MISSING_ACCOUNT_NUMBER
                                            )
                    )
            );
        }
    }

    @Nested
    class createNewAccountTypeTests {

        CreateAccountTypeRequest request;

        @BeforeEach
        public void setUp() {
            request = new CreateAccountTypeRequest(
                    "CURRENT",
                    new BigDecimal("400000"),
                    30L,
                    new BigDecimal("600000"),
                    40L,
                    new BigDecimal("100000")
            );
        }

        @Test
        public void shouldPersistAllFieldsAndMapResponse_whenRequestIsValid() {
            AccountTypeDetails response =
                    accountService.createNewAccountType(request);

            AccountType saved = accountTypeRepository.findAll()
                    .stream()
                    .filter(type ->
                            type.getAccountTypeName().equals("CURRENT"))
                    .findFirst()
                    .orElseThrow();

            assertEquals(2L, accountTypeRepository.count());

            assertAll(
                    () -> assertEquals(
                            request.accountTypeName(),
                            saved.getAccountTypeName()
                    ),
                    () -> assertEquals(
                            request.dailySendTransactionCountLimit(),
                            saved.getDailySendTransactionCountLimit()
                    ),
                    () -> assertEquals(
                            request.dailyReceiveTransactionCountLimit(),
                            saved.getDailyReceiveTransactionCountLimit()
                    )
            );

            assertMoney(
                    "400000",
                    saved.getDailySendTransactionAmountLimit()
            );
            assertMoney(
                    "600000",
                    saved.getDailyReceiveTransactionAmountLimit()
            );
            assertMoney(
                    "100000",
                    saved.getMaxSendTransactionAmount()
            );

            assertAll(
                    () -> assertEquals(
                            request.accountTypeName(),
                            response.accountTypeName()
                    ),
                    () -> assertEquals(
                            request.dailySendTransactionCountLimit(),
                            response.dailySendTransactionCountLimit()
                    ),
                    () -> assertEquals(
                            request.dailyReceiveTransactionCountLimit(),
                            response.dailyReceiveTransactionCountLimit()
                    )
            );

            assertMoney(
                    "400000",
                    response.dailySendTransactionAmountLimit()
            );
            assertMoney(
                    "600000",
                    response.dailyReceiveTransactionAmountLimit()
            );
            assertMoney(
                    "100000",
                    response.maxSendTransactionAmount()
            );
        }

        @Test
        public void shouldRejectCreation_whenAccountTypeNameAlreadyExists() {
            request = new CreateAccountTypeRequest(
                    "SAVINGS",
                    request.dailySendTransactionAmountLimit(),
                    request.dailySendTransactionCountLimit(),
                    request.dailyReceiveTransactionAmountLimit(),
                    request.dailyReceiveTransactionCountLimit(),
                    request.maxSendTransactionAmount()
            );

            assertThrows(
                    InvalidRequestException.class,
                    () -> accountService.createNewAccountType(request)
            );

            assertEquals(1L, accountTypeRepository.count());

            AccountType existing = accountTypeRepository
                    .findById(accountType.getId())
                    .orElseThrow();

            assertMoney(
                    "200000",
                    existing.getDailySendTransactionAmountLimit()
            );
        }
    }

    @Nested
    class existenceTests {

        @Test
        public void shouldCheckAccountNumberExistence() {
            saveAccount(AccountStatus.ACTIVE);

            assertTrue(
                    accountService.existsByAccountNumber(ACCOUNT_NUMBER)
            );

            assertFalse(
                    accountService.existsByAccountNumber(
                            MISSING_ACCOUNT_NUMBER
                    )
            );
        }

        @Test
        public void shouldCheckAccountNumberAndOwnership() {
            saveAccount(AccountStatus.ACTIVE);

            assertAll(
                    () -> assertTrue(
                            accountService.existsByAccountNumberAndUserId(
                                    ACCOUNT_NUMBER,
                                    USER_ID
                            )
                    ),
                    () -> assertFalse(
                            accountService.existsByAccountNumberAndUserId(
                                    ACCOUNT_NUMBER,
                                    OTHER_USER_ID
                            )
                    ),
                    () -> assertFalse(
                            accountService.existsByAccountNumberAndUserId(
                                    MISSING_ACCOUNT_NUMBER,
                                    USER_ID
                            )
                    )
            );
        }
    }

    @Nested
    class verifyAccountHolderTests {

        @Test
        public void shouldReturnHolderName_whenAccountExists() {
            saveAccount(AccountStatus.ACTIVE);

            VerifyAccountHolderResponse response =
                    accountService.verifyAccountHolder(ACCOUNT_NUMBER);

            assertEquals(
                    new VerifyAccountHolderResponse("Adnan"),
                    response
            );
        }

        @Test
        public void shouldThrowException_whenAccountDoesNotExist() {
            assertThrows(
                    InvalidAccountNumberException.class,
                    () -> accountService.verifyAccountHolder(
                            MISSING_ACCOUNT_NUMBER
                    )
            );
        }
    }

    @Nested
    class blockAccountTests {

        @Test
        public void shouldPersistBlockedStatus_whenCalledInsideTransaction() {
            BankAccount original = saveAccount(AccountStatus.ACTIVE);

            transactionTemplate.executeWithoutResult(status -> {
                BankAccount managed =
                        accountService.getBankAccountByAccountNumberForUpdate(
                                ACCOUNT_NUMBER
                        );

                accountService.blockAccount(managed);
            });

            BankAccount persisted = findAccount();

            assertAll(
                    () -> assertEquals(
                            AccountStatus.BLOCKED,
                            persisted.getStatus()
                    ),
                    () -> assertEquals(
                            original.getPin(),
                            persisted.getPin()
                    )
            );

            assertMoney("1000", persisted.getBalance());
        }

        @Test
        public void shouldRollbackBlocking_whenSurroundingTransactionFails() {
            saveAccount(AccountStatus.ACTIVE);

            assertThrows(
                    IllegalStateException.class,
                    () -> transactionTemplate.executeWithoutResult(
                            status -> {
                                BankAccount managed =
                                        accountService
                                                .getBankAccountByAccountNumberForUpdate(
                                                        ACCOUNT_NUMBER
                                                );

                                accountService.blockAccount(managed);

                                throw new IllegalStateException(
                                        "Simulated failure after blocking"
                                );
                            }
                    )
            );

            assertEquals(
                    AccountStatus.ACTIVE,
                    findAccount().getStatus()
            );
        }
    }
}