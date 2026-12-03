package com.adnan.bankapp.banking.integration;


import com.adnan.bankapp.banking.account.entity.AccountType;
import com.adnan.bankapp.banking.account.entity.BankAccount;
import com.adnan.bankapp.banking.account.enums.AccountStatus;
import com.adnan.bankapp.banking.account.mapper.AccountMapper;
import com.adnan.bankapp.banking.account.repository.AccountRepository;
import com.adnan.bankapp.banking.account.repository.AccountTypeRepository;
import com.adnan.bankapp.banking.account.util.AccountNumberGenerator;
import com.adnan.bankapp.banking.exception.*;
import com.adnan.bankapp.banking.feign.service.BranchClientService;
import com.adnan.bankapp.banking.transaction.dto.*;
import com.adnan.bankapp.banking.transaction.entity.Transaction;
import com.adnan.bankapp.banking.transaction.enums.TransactionPurpose;
import com.adnan.bankapp.banking.transaction.enums.TransactionType;
import com.adnan.bankapp.banking.integration.config.TransactionIntegrationTestConfiguration;
import com.adnan.bankapp.banking.transaction.repository.TransactionRepository;
import com.adnan.bankapp.banking.transaction.service.TransactionService;
import com.bankapp.common.dto.MyDetails;
import com.bankapp.common.exception.InvalidRequestException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;

@SpringBootTest(
        classes = TransactionIntegrationTestConfiguration.class,
        properties = {
                "spring.config.location="
                        + "classpath:/application-transaction-test.yml"
        }
)
public class TransactionServiceIntegrationTest {

    @Autowired
    TransactionService transactionService;

    @Autowired
    AccountRepository accountRepository;

    @Autowired
    AccountTypeRepository accountTypeRepository;

    @Autowired
    StringRedisTemplate stringRedisTemplate;

    @Autowired
    PasswordEncoder passwordEncoder;

    @MockitoSpyBean
    TransactionRepository transactionRepository;

    // These dependencies are required to construct AccountService,
    // but none is used by the transaction methods under test.

    @MockitoBean
    AccountNumberGenerator accountNumberGenerator;

    @MockitoBean
    AccountMapper accountMapper;

    @MockitoBean
    BranchClientService branchClientService;

    private static final String SENDER_NUMBER = "1000000001";
    private static final String RECEIVER_NUMBER = "2000000001";
    private static final String OTHER_NUMBER = "3000000001";
    private static final String MISSING_NUMBER = "9999999999";

    private static final String PIN = "1234";
    private static final String WRONG_PIN = "9999";

    private static final Long USER_ID = 10L;
    private static final Long RECEIVER_USER_ID = 20L;

    private static final String FAILED_PIN_PREFIX =
            "failed:pin:validation:attempt:";

    private final MyDetails user =
            new MyDetails("sender@example.com", USER_ID);

    private final MyDetails admin =
            new MyDetails("admin@example.com", 99L);

    AccountType senderType;
    AccountType receiverType;

    BankAccount sender;
    BankAccount receiver;

    enum LimitScenario {
        SENDER_AMOUNT,
        SENDER_COUNT,
        RECEIVER_AMOUNT,
        RECEIVER_COUNT
    }

    enum HistoryViewer {
        USER,
        ADMIN
    }

    @BeforeEach
    public void setUp() {
        transactionRepository.deleteAllInBatch();
        accountRepository.deleteAllInBatch();
        accountTypeRepository.deleteAllInBatch();

        stringRedisTemplate.delete(List.of(
                failedPinKey(SENDER_NUMBER),
                failedPinKey(RECEIVER_NUMBER),
                failedPinKey(OTHER_NUMBER)
        ));

        senderType = saveAccountType("SENDER_TYPE");
        receiverType = saveAccountType("RECEIVER_TYPE");

        sender = saveAccount(
                SENDER_NUMBER,
                USER_ID,
                "Sender",
                senderType,
                "10000"
        );

        receiver = saveAccount(
                RECEIVER_NUMBER,
                RECEIVER_USER_ID,
                "Receiver",
                receiverType,
                "1000"
        );
    }

    private String failedPinKey(String accountNumber) {
        return FAILED_PIN_PREFIX + accountNumber;
    }

    private AccountType saveAccountType(String name) {
        AccountType type = new AccountType();
        type.setAccountTypeName(name);

        type.setDailySendTransactionAmountLimit(
                new BigDecimal("1000000")
        );
        type.setDailySendTransactionCountLimit(100L);

        type.setDailyReceiveTransactionAmountLimit(
                new BigDecimal("1000000")
        );
        type.setDailyReceiveTransactionCountLimit(100L);

        type.setMaxSendTransactionAmount(
                new BigDecimal("100000")
        );

        return accountTypeRepository.saveAndFlush(type);
    }

    private BankAccount saveAccount(
            String accountNumber,
            Long userId,
            String name,
            AccountType type,
            String balance
    ) {
        BankAccount account = new BankAccount();
        account.setAccountNumber(accountNumber);
        account.setUserId(userId);
        account.setAccountHolderName(name);
        account.setAccountType(type);
        account.setBalance(new BigDecimal(balance));
        account.setBranchCode("BR001");
        account.setPin(passwordEncoder.encode(PIN));
        account.setStatus(AccountStatus.ACTIVE);

        return accountRepository.saveAndFlush(account);
    }

    private BankAccount findAccount(String accountNumber) {
        return accountRepository.findByAccountNumber(accountNumber)
                .orElseThrow();
    }

    private TransactionRequest sendRequest(
            String senderNumber,
            String receiverNumber,
            String pin,
            String amount
    ) {
        // Important: your record constructor takes RECEIVER first.
        return new TransactionRequest(
                receiverNumber,
                senderNumber,
                pin,
                new BigDecimal(amount),
                TransactionPurpose.PERSONAL
        );
    }

    private TransactionRequest validSendRequest() {
        return sendRequest(
                SENDER_NUMBER,
                RECEIVER_NUMBER,
                PIN,
                "100"
        );
    }

    private Transaction saveHistoricalTransaction(
            BankAccount from,
            BankAccount to,
            String amount,
            Instant time,
            TransactionPurpose purpose
    ) {
        Transaction transaction = new Transaction();
        transaction.setSender(from);
        transaction.setReceiver(to);
        transaction.setAmount(new BigDecimal(amount));
        transaction.setTime(time);
        transaction.setTransactionPurpose(purpose);

        transaction.setInitiatedByUserId(
                from == null ? admin.id() : from.getUserId()
        );

        // Historical fixtures are inserted directly to exercise queries.
        // They intentionally do not recalculate account balances.
        return transactionRepository.saveAndFlush(transaction);
    }

    private void assertMoney(String expected, BigDecimal actual) {
        assertNotNull(actual);

        assertEquals(
                0,
                new BigDecimal(expected).compareTo(actual),
                "Unexpected monetary value"
        );
    }

    private void assertBalancesUnchanged() {
        assertMoney(
                "10000",
                findAccount(SENDER_NUMBER).getBalance()
        );

        assertMoney(
                "1000",
                findAccount(RECEIVER_NUMBER).getBalance()
        );
    }

    private void assertRejectedWithoutTransaction() {
        assertBalancesUnchanged();
        assertEquals(0L, transactionRepository.count());
    }

    private Page<TransactionResponse> history(
            HistoryViewer viewer,
            String accountNumber,
            Long ownerId,
            TransactionFilter filter,
            Pageable pageable
    ) {
        if (viewer == HistoryViewer.USER) {
            return transactionService.getTransactionHistoryForUser(
                    accountNumber,
                    ownerId,
                    filter,
                    pageable
            );
        }

        return transactionService.getTransactionHistoryForAdmin(
                accountNumber,
                admin.id(),
                filter,
                pageable
        );
    }

    private TransactionFilter noFilter() {
        return new TransactionFilter(null, null, null, null);
    }

    @Nested
    class sendTests {

        @ParameterizedTest
        @ValueSource(booleans = {false, true})
        public void shouldTransferMoney_whenRequestIsValid(
                boolean reverseAccountOrder
        ) {
            String from = reverseAccountOrder
                    ? RECEIVER_NUMBER : SENDER_NUMBER;

            String to = reverseAccountOrder
                    ? SENDER_NUMBER : RECEIVER_NUMBER;

            MyDetails initiator = reverseAccountOrder
                    ? new MyDetails(
                    "receiver@example.com",
                    RECEIVER_USER_ID
            )
                    : user;

            Instant before = Instant.now();

            TransactionResponse response = transactionService.send(
                    sendRequest(from, to, PIN, "100"),
                    initiator
            );

            Instant after = Instant.now();

            assertMoney(
                    reverseAccountOrder ? "10100" : "9900",
                    findAccount(SENDER_NUMBER).getBalance()
            );

            assertMoney(
                    reverseAccountOrder ? "900" : "1100",
                    findAccount(RECEIVER_NUMBER).getBalance()
            );

            // Total funds are conserved.
            assertMoney(
                    "11000",
                    findAccount(SENDER_NUMBER).getBalance()
                            .add(findAccount(RECEIVER_NUMBER).getBalance())
            );

            assertEquals(1L, transactionRepository.count());

            Transaction saved =
                    transactionRepository.findAll().getFirst();

            assertAll(
                    () -> assertEquals(
                            from,
                            saved.getSender().getAccountNumber()
                    ),
                    () -> assertEquals(
                            to,
                            saved.getReceiver().getAccountNumber()
                    ),
                    () -> assertEquals(
                            initiator.id(),
                            saved.getInitiatedByUserId()
                    ),
                    () -> assertEquals(
                            TransactionPurpose.PERSONAL,
                            saved.getTransactionPurpose()
                    ),
                    () -> assertEquals(
                            TransactionType.SEND,
                            response.transactionType()
                    ),
                    () -> assertEquals(
                            to,
                            response.accountNumber()
                    ),
                    () -> assertEquals(
                            reverseAccountOrder ? "Sender" : "Receiver",
                            response.name()
                    ),
                    () -> assertEquals(
                            TransactionPurpose.PERSONAL,
                            response.transactionPurpose()
                    ),
                    () -> assertNotNull(response.time())
            );

            assertMoney("100", saved.getAmount());
            assertMoney("100", response.amount());

            // Allow for database timestamp precision rounding.
            assertFalse(
                    saved.getTime().isBefore(before.minusMillis(1))
            );
            assertFalse(
                    saved.getTime().isAfter(after.plusMillis(1))
            );
        }

        @Test
        public void shouldRejectTransfer_whenAccountsAreSame() {
            assertThrows(
                    InvalidRequestException.class,
                    () -> transactionService.send(
                            sendRequest(
                                    SENDER_NUMBER,
                                    SENDER_NUMBER,
                                    PIN,
                                    "100"
                            ),
                            user
                    )
            );

            assertRejectedWithoutTransaction();
        }

        @Test
        public void shouldRejectTransfer_whenSenderDoesNotBelongToUser() {
            assertThrows(
                    InvalidAccountNumberException.class,
                    () -> transactionService.send(
                            validSendRequest(),
                            new MyDetails("other@example.com", 999L)
                    )
            );

            assertRejectedWithoutTransaction();
        }

        @Test
        public void shouldRejectTransfer_whenSenderDoesNotExist() {
            assertThrows(
                    InvalidAccountNumberException.class,
                    () -> transactionService.send(
                            sendRequest(
                                    MISSING_NUMBER,
                                    RECEIVER_NUMBER,
                                    PIN,
                                    "100"
                            ),
                            user
                    )
            );

            assertRejectedWithoutTransaction();
        }

        @Test
        public void shouldRejectTransfer_whenReceiverDoesNotExist() {
            assertThrows(
                    InvalidAccountNumberException.class,
                    () -> transactionService.send(
                            sendRequest(
                                    SENDER_NUMBER,
                                    MISSING_NUMBER,
                                    PIN,
                                    "100"
                            ),
                            user
                    )
            );

            assertRejectedWithoutTransaction();
        }

        @Test
        public void shouldRejectTransfer_whenAmountExceedsPerTransactionLimit() {
            senderType.setMaxSendTransactionAmount(
                    new BigDecimal("50")
            );
            accountTypeRepository.saveAndFlush(senderType);

            assertThrows(
                    InvalidRequestException.class,
                    () -> transactionService.send(
                            validSendRequest(),
                            user
                    )
            );

            assertRejectedWithoutTransaction();
        }

        @Test
        public void shouldAllowTransfer_whenAmountEqualsPerTransactionLimit() {
            senderType.setMaxSendTransactionAmount(
                    new BigDecimal("100")
            );
            accountTypeRepository.saveAndFlush(senderType);

            transactionService.send(validSendRequest(), user);

            assertMoney(
                    "9900",
                    findAccount(SENDER_NUMBER).getBalance()
            );
            assertEquals(1L, transactionRepository.count());
        }

        @ParameterizedTest
        @EnumSource(
                value = AccountStatus.class,
                names = "ACTIVE",
                mode = EnumSource.Mode.EXCLUDE
        )
        public void shouldRejectTransfer_whenSenderIsNotActive(
                AccountStatus status
        ) {
            sender.setStatus(status);
            accountRepository.saveAndFlush(sender);

            assertThrows(
                    InvalidAccountStatusException.class,
                    () -> transactionService.send(
                            validSendRequest(),
                            user
                    )
            );

            assertRejectedWithoutTransaction();
            assertEquals(
                    status,
                    findAccount(SENDER_NUMBER).getStatus()
            );
        }

        @ParameterizedTest
        @EnumSource(
                value = AccountStatus.class,
                names = "ACTIVE",
                mode = EnumSource.Mode.EXCLUDE
        )
        public void shouldRejectTransfer_whenReceiverIsNotActive(
                AccountStatus status
        ) {
            receiver.setStatus(status);
            accountRepository.saveAndFlush(receiver);

            assertThrows(
                    InvalidAccountStatusException.class,
                    () -> transactionService.send(
                            validSendRequest(),
                            user
                    )
            );

            assertRejectedWithoutTransaction();
        }

        @Test
        public void shouldRejectTransfer_whenBalanceIsInsufficient() {
            assertThrows(
                    InsufficientBalanceException.class,
                    () -> transactionService.send(
                            sendRequest(
                                    SENDER_NUMBER,
                                    RECEIVER_NUMBER,
                                    PIN,
                                    "10001"
                            ),
                            user
                    )
            );

            assertRejectedWithoutTransaction();
        }

        @Test
        public void shouldAllowTransfer_whenAmountEqualsBalance() {
            transactionService.send(
                    sendRequest(
                            SENDER_NUMBER,
                            RECEIVER_NUMBER,
                            PIN,
                            "10000"
                    ),
                    user
            );

            assertMoney(
                    "0",
                    findAccount(SENDER_NUMBER).getBalance()
            );
            assertMoney(
                    "11000",
                    findAccount(RECEIVER_NUMBER).getBalance()
            );
            assertEquals(1L, transactionRepository.count());
        }

        @Test
        public void shouldRollbackBalances_whenTransactionSavingFails() {
            RuntimeException exception =
                    new RuntimeException("Transaction save failed");

            doThrow(exception)
                    .when(transactionRepository)
                    .save(any(Transaction.class));

            RuntimeException actual = assertThrows(
                    RuntimeException.class,
                    () -> transactionService.send(
                            validSendRequest(),
                            user
                    )
            );

            assertSame(exception, actual);

            // Both balances were mutated before save(),
            // but neither change should commit.
            assertRejectedWithoutTransaction();
        }
    }

    @Nested
    class pinValidationTests {

        @Test
        public void shouldTrackFailedAttempt_whenPinIsIncorrect() {
            assertThrows(
                    IncorrectPinException.class,
                    () -> transactionService.send(
                            sendRequest(
                                    SENDER_NUMBER,
                                    RECEIVER_NUMBER,
                                    WRONG_PIN,
                                    "100"
                            ),
                            user
                    )
            );

            assertRejectedWithoutTransaction();

            String key = failedPinKey(SENDER_NUMBER);

            assertEquals(
                    "1",
                    stringRedisTemplate.opsForValue().get(key)
            );

            Long ttl = stringRedisTemplate.getExpire(
                    key,
                    TimeUnit.SECONDS
            );

            assertNotNull(ttl);
            assertTrue(ttl > 0 && ttl <= 86400);

            assertEquals(
                    AccountStatus.ACTIVE,
                    findAccount(SENDER_NUMBER).getStatus()
            );
        }

        @Test
        public void shouldPersistBlocking_whenFifthWrongPinIsEntered() {
            TransactionRequest request = sendRequest(
                    SENDER_NUMBER,
                    RECEIVER_NUMBER,
                    WRONG_PIN,
                    "100"
            );

            for (int attempt = 1; attempt <= 4; attempt++) {
                assertThrows(
                        IncorrectPinException.class,
                        () -> transactionService.send(request, user)
                );

                assertEquals(
                        String.valueOf(attempt),
                        stringRedisTemplate.opsForValue().get(
                                failedPinKey(SENDER_NUMBER)
                        )
                );
            }

            assertThrows(
                    PinValidationLimitExceededException.class,
                    () -> transactionService.send(request, user)
            );

            assertRejectedWithoutTransaction();

            // noRollbackFor must allow this status change to commit.
            assertEquals(
                    AccountStatus.BLOCKED,
                    findAccount(SENDER_NUMBER).getStatus()
            );

            assertNull(
                    stringRedisTemplate.opsForValue().get(
                            failedPinKey(SENDER_NUMBER)
                    )
            );
        }

        @Test
        public void shouldBlockAccount_whenStoredAttemptCountIsAlreadyFive() {
            stringRedisTemplate.opsForValue().set(
                    failedPinKey(SENDER_NUMBER),
                    "5"
            );

            // Even a correct PIN is rejected at the pre-existing limit.
            assertThrows(
                    PinValidationLimitExceededException.class,
                    () -> transactionService.send(
                            validSendRequest(),
                            user
                    )
            );

            assertRejectedWithoutTransaction();

            assertEquals(
                    AccountStatus.BLOCKED,
                    findAccount(SENDER_NUMBER).getStatus()
            );

            assertNull(
                    stringRedisTemplate.opsForValue().get(
                            failedPinKey(SENDER_NUMBER)
                    )
            );
        }

        @Test
        public void shouldClearFailedAttempts_whenPinIsCorrect() {
            stringRedisTemplate.opsForValue().set(
                    failedPinKey(SENDER_NUMBER),
                    "3"
            );

            transactionService.send(validSendRequest(), user);

            assertNull(
                    stringRedisTemplate.opsForValue().get(
                            failedPinKey(SENDER_NUMBER)
                    )
            );

            assertMoney(
                    "9900",
                    findAccount(SENDER_NUMBER).getBalance()
            );
            assertEquals(1L, transactionRepository.count());
        }
    }

    @Nested
    class transactionLimitTests {

        @ParameterizedTest
        @EnumSource(LimitScenario.class)
        public void shouldRejectTransfer_whenRollingLimitIsExceeded(
                LimitScenario scenario
        ) {
            switch (scenario) {
                case SENDER_AMOUNT ->
                        senderType.setDailySendTransactionAmountLimit(
                                new BigDecimal("200")
                        );

                case SENDER_COUNT ->
                        senderType.setDailySendTransactionCountLimit(1L);

                case RECEIVER_AMOUNT ->
                        receiverType.setDailyReceiveTransactionAmountLimit(
                                new BigDecimal("200")
                        );

                case RECEIVER_COUNT ->
                        receiverType.setDailyReceiveTransactionCountLimit(1L);
            }

            accountTypeRepository.saveAndFlush(senderType);
            accountTypeRepository.saveAndFlush(receiverType);

            saveHistoricalTransaction(
                    sender,
                    receiver,
                    "150",
                    Instant.now().minus(1, ChronoUnit.HOURS),
                    TransactionPurpose.PERSONAL
            );

            assertThrows(
                    TransactionLimitExceededException.class,
                    () -> transactionService.send(
                            validSendRequest(),
                            user
                    )
            );

            assertBalancesUnchanged();

            // Only the seeded historical transaction remains.
            assertEquals(1L, transactionRepository.count());
        }

        @Test
        public void shouldAllowTransfer_whenAmountExactlyUsesRemainingLimits() {
            senderType.setDailySendTransactionAmountLimit(
                    new BigDecimal("250")
            );
            receiverType.setDailyReceiveTransactionAmountLimit(
                    new BigDecimal("250")
            );

            senderType.setDailySendTransactionCountLimit(2L);
            receiverType.setDailyReceiveTransactionCountLimit(2L);

            accountTypeRepository.saveAndFlush(senderType);
            accountTypeRepository.saveAndFlush(receiverType);

            saveHistoricalTransaction(
                    sender,
                    receiver,
                    "150",
                    Instant.now().minus(1, ChronoUnit.HOURS),
                    TransactionPurpose.PERSONAL
            );

            transactionService.send(validSendRequest(), user);

            assertEquals(2L, transactionRepository.count());
            assertMoney(
                    "9900",
                    findAccount(SENDER_NUMBER).getBalance()
            );
            assertMoney(
                    "1100",
                    findAccount(RECEIVER_NUMBER).getBalance()
            );
        }

        @Test
        public void shouldIgnoreTransactionsOlderThanTwentyFourHours() {
            senderType.setDailySendTransactionAmountLimit(
                    new BigDecimal("100")
            );
            receiverType.setDailyReceiveTransactionAmountLimit(
                    new BigDecimal("100")
            );

            senderType.setDailySendTransactionCountLimit(1L);
            receiverType.setDailyReceiveTransactionCountLimit(1L);

            accountTypeRepository.saveAndFlush(senderType);
            accountTypeRepository.saveAndFlush(receiverType);

            saveHistoricalTransaction(
                    sender,
                    receiver,
                    "1000",
                    Instant.now().minus(25, ChronoUnit.HOURS),
                    TransactionPurpose.PERSONAL
            );

            transactionService.send(validSendRequest(), user);

            assertEquals(2L, transactionRepository.count());
            assertMoney(
                    "9900",
                    findAccount(SENDER_NUMBER).getBalance()
            );
        }

        @Test
        public void shouldExcludeDepositsFromReceiverRollingLimits() {
            receiverType.setDailyReceiveTransactionAmountLimit(
                    new BigDecimal("100")
            );
            receiverType.setDailyReceiveTransactionCountLimit(1L);

            accountTypeRepository.saveAndFlush(receiverType);

            saveHistoricalTransaction(
                    null,
                    receiver,
                    "5000",
                    Instant.now().minus(1, ChronoUnit.HOURS),
                    TransactionPurpose.DEPOSIT
            );

            transactionService.send(validSendRequest(), user);

            assertEquals(2L, transactionRepository.count());
            assertMoney(
                    "1100",
                    findAccount(RECEIVER_NUMBER).getBalance()
            );
        }
    }

    @Nested
    class depositTests {

        @Test
        public void shouldIncreaseBalanceAndSaveTransaction_whenAccountIsActive() {
            DepositResponse response = transactionService.deposit(
                    new DepositRequest(
                            RECEIVER_NUMBER,
                            new BigDecimal("500")
                    ),
                    admin
            );

            assertMoney(
                    "1500",
                    findAccount(RECEIVER_NUMBER).getBalance()
            );
            assertMoney(
                    "10000",
                    findAccount(SENDER_NUMBER).getBalance()
            );

            assertEquals(1L, transactionRepository.count());

            Transaction saved =
                    transactionRepository.findAll().getFirst();

            assertAll(
                    () -> assertNull(saved.getSender()),
                    () -> assertEquals(
                            RECEIVER_NUMBER,
                            saved.getReceiver().getAccountNumber()
                    ),
                    () -> assertEquals(
                            admin.id(),
                            saved.getInitiatedByUserId()
                    ),
                    () -> assertEquals(
                            TransactionPurpose.DEPOSIT,
                            saved.getTransactionPurpose()
                    ),
                    () -> assertEquals(
                            RECEIVER_NUMBER,
                            response.accountNumber()
                    ),
                    () -> assertNotNull(response.time())
            );

            assertMoney("500", saved.getAmount());
            assertMoney("500", response.amount());
        }

        @ParameterizedTest
        @EnumSource(
                value = AccountStatus.class,
                names = "ACTIVE",
                mode = EnumSource.Mode.EXCLUDE
        )
        public void shouldRejectDeposit_whenAccountIsNotActive(
                AccountStatus status
        ) {
            receiver.setStatus(status);
            accountRepository.saveAndFlush(receiver);

            assertThrows(
                    InvalidAccountStatusException.class,
                    () -> transactionService.deposit(
                            new DepositRequest(
                                    RECEIVER_NUMBER,
                                    new BigDecimal("500")
                            ),
                            admin
                    )
            );

            assertRejectedWithoutTransaction();
        }

        @Test
        public void shouldRejectDeposit_whenAccountDoesNotExist() {
            assertThrows(
                    InvalidAccountNumberException.class,
                    () -> transactionService.deposit(
                            new DepositRequest(
                                    MISSING_NUMBER,
                                    new BigDecimal("500")
                            ),
                            admin
                    )
            );

            assertRejectedWithoutTransaction();
        }

        @Test
        public void shouldNotChangeBalance_whenSavingDepositFails() {
            doThrow(new RuntimeException("Deposit save failed"))
                    .when(transactionRepository)
                    .save(any(Transaction.class));

            assertThrows(
                    RuntimeException.class,
                    () -> transactionService.deposit(
                            new DepositRequest(
                                    RECEIVER_NUMBER,
                                    new BigDecimal("500")
                            ),
                            admin
                    )
            );

            assertRejectedWithoutTransaction();
        }
    }

    @Nested
    class transactionHistoryTests {

        Instant baseTime;

        @BeforeEach
        public void seedHistory() {
            BankAccount other = saveAccount(
                    OTHER_NUMBER,
                    30L,
                    "Other",
                    receiverType,
                    "1000"
            );

            baseTime = Instant.now()
                    .minus(2, ChronoUnit.HOURS)
                    .truncatedTo(ChronoUnit.SECONDS);

            // Viewed from SENDER_NUMBER:
            // SEND 100 to receiver
            saveHistoricalTransaction(
                    sender,
                    receiver,
                    "100",
                    baseTime,
                    TransactionPurpose.PERSONAL
            );

            // RECEIVE 200 from receiver
            saveHistoricalTransaction(
                    receiver,
                    sender,
                    "200",
                    baseTime.plusSeconds(60),
                    TransactionPurpose.SELF
            );

            // DEPOSIT 300
            saveHistoricalTransaction(
                    null,
                    sender,
                    "300",
                    baseTime.plusSeconds(120),
                    TransactionPurpose.DEPOSIT
            );

            // SEND 400 to another account
            saveHistoricalTransaction(
                    sender,
                    other,
                    "400",
                    baseTime.plusSeconds(180),
                    TransactionPurpose.OTHERS
            );

            // Unrelated transaction: must not appear.
            saveHistoricalTransaction(
                    receiver,
                    other,
                    "500",
                    baseTime.plusSeconds(240),
                    TransactionPurpose.PERSONAL
            );
        }

        @Test
        public void shouldRejectUserHistory_whenAccountIsNotOwnedByUser() {
            assertThrows(
                    InvalidAccountNumberException.class,
                    () -> transactionService.getTransactionHistoryForUser(
                            SENDER_NUMBER,
                            999L,
                            noFilter(),
                            PageRequest.of(0, 10)
                    )
            );
        }

        @ParameterizedTest
        @EnumSource(HistoryViewer.class)
        public void shouldRejectHistory_whenAccountDoesNotExist(
                HistoryViewer viewer
        ) {
            assertThrows(
                    InvalidAccountNumberException.class,
                    () -> history(
                            viewer,
                            MISSING_NUMBER,
                            USER_ID,
                            noFilter(),
                            PageRequest.of(0, 10)
                    )
            );
        }

        @ParameterizedTest
        @EnumSource(HistoryViewer.class)
        public void shouldReturnOnlyRelevantTransactionsWithCorrectMapping(
                HistoryViewer viewer
        ) {
            Page<TransactionResponse> result = history(
                    viewer,
                    SENDER_NUMBER,
                    USER_ID,
                    noFilter(),
                    PageRequest.of(
                            0,
                            10,
                            Sort.by("time").ascending()
                    )
            );

            assertEquals(4L, result.getTotalElements());

            List<TransactionResponse> content = result.getContent();

            assertEquals(
                    new TransactionResponse(
                            TransactionType.SEND,
                            "Receiver",
                            RECEIVER_NUMBER,
                            content.get(0).amount(),
                            LocalDateTime.ofInstant(
                                    baseTime,
                                    ZoneId.systemDefault()
                            ),
                            TransactionPurpose.PERSONAL
                    ),
                    content.get(0)
            );
            assertMoney("100", content.get(0).amount());

            assertAll(
                    () -> assertEquals(
                            TransactionType.RECEIVE,
                            content.get(1).transactionType()
                    ),
                    () -> assertEquals(
                            "Receiver",
                            content.get(1).name()
                    ),
                    () -> assertEquals(
                            RECEIVER_NUMBER,
                            content.get(1).accountNumber()
                    ),
                    () -> assertEquals(
                            TransactionPurpose.SELF,
                            content.get(1).transactionPurpose()
                    ),
                    () -> assertEquals(
                            TransactionType.DEPOSIT,
                            content.get(2).transactionType()
                    ),
                    () -> assertEquals(
                            "CASH_DEPOSIT",
                            content.get(2).name()
                    ),
                    () -> assertEquals(
                            "CASH_DEPOSIT",
                            content.get(2).accountNumber()
                    ),
                    () -> assertEquals(
                            TransactionPurpose.DEPOSIT,
                            content.get(2).transactionPurpose()
                    ),
                    () -> assertEquals(
                            OTHER_NUMBER,
                            content.get(3).accountNumber()
                    )
            );

            assertMoney("200", content.get(1).amount());
            assertMoney("300", content.get(2).amount());
            assertMoney("400", content.get(3).amount());
        }

        @ParameterizedTest
        @EnumSource(HistoryViewer.class)
        public void shouldFilterHistoryByTransactionType(
                HistoryViewer viewer
        ) {
            for (TransactionType type : TransactionType.values()) {
                Page<TransactionResponse> result = history(
                        viewer,
                        SENDER_NUMBER,
                        USER_ID,
                        new TransactionFilter(
                                null,
                                null,
                                type,
                                null
                        ),
                        PageRequest.of(0, 10)
                );

                assertEquals(
                        type == TransactionType.SEND ? 2L : 1L,
                        result.getTotalElements()
                );

                assertTrue(
                        result.getContent().stream().allMatch(
                                transaction ->
                                        transaction.transactionType() == type
                        )
                );
            }
        }

        @ParameterizedTest
        @EnumSource(HistoryViewer.class)
        public void shouldApplyInclusiveAmountFilters(
                HistoryViewer viewer
        ) {
            Page<TransactionResponse> result = history(
                    viewer,
                    SENDER_NUMBER,
                    USER_ID,
                    new TransactionFilter(
                            new BigDecimal("200"),
                            new BigDecimal("300"),
                            null,
                            null
                    ),
                    PageRequest.of(
                            0,
                            10,
                            Sort.by("amount").ascending()
                    )
            );

            assertEquals(2L, result.getTotalElements());

            assertMoney("200", result.getContent().get(0).amount());
            assertMoney("300", result.getContent().get(1).amount());
        }

        @ParameterizedTest
        @EnumSource(HistoryViewer.class)
        public void shouldFilterHistoryByCounterparty(
                HistoryViewer viewer
        ) {
            Page<TransactionResponse> result = history(
                    viewer,
                    SENDER_NUMBER,
                    USER_ID,
                    new TransactionFilter(
                            null,
                            null,
                            null,
                            RECEIVER_NUMBER
                    ),
                    PageRequest.of(0, 10)
            );

            assertEquals(2L, result.getTotalElements());

            assertTrue(
                    result.getContent().stream().allMatch(
                            transaction -> RECEIVER_NUMBER.equals(
                                    transaction.accountNumber()
                            )
                    )
            );
        }

        @ParameterizedTest
        @EnumSource(HistoryViewer.class)
        public void shouldApplyCombinedFilters(
                HistoryViewer viewer
        ) {
            Page<TransactionResponse> result = history(
                    viewer,
                    SENDER_NUMBER,
                    USER_ID,
                    new TransactionFilter(
                            new BigDecimal("100"),
                            new BigDecimal("200"),
                            TransactionType.SEND,
                            RECEIVER_NUMBER
                    ),
                    PageRequest.of(0, 10)
            );

            assertEquals(1L, result.getTotalElements());

            TransactionResponse transaction =
                    result.getContent().getFirst();

            assertEquals(
                    TransactionType.SEND,
                    transaction.transactionType()
            );
            assertMoney("100", transaction.amount());
        }

        @ParameterizedTest
        @EnumSource(HistoryViewer.class)
        public void shouldApplyPaginationAndSorting(
                HistoryViewer viewer
        ) {
            Page<TransactionResponse> firstPage = history(
                    viewer,
                    SENDER_NUMBER,
                    USER_ID,
                    noFilter(),
                    PageRequest.of(
                            0,
                            2,
                            Sort.by("time").descending()
                    )
            );

            Page<TransactionResponse> secondPage = history(
                    viewer,
                    SENDER_NUMBER,
                    USER_ID,
                    noFilter(),
                    PageRequest.of(
                            1,
                            2,
                            Sort.by("time").descending()
                    )
            );

            assertAll(
                    () -> assertEquals(
                            4L,
                            firstPage.getTotalElements()
                    ),
                    () -> assertEquals(
                            2,
                            firstPage.getTotalPages()
                    ),
                    () -> assertEquals(
                            2,
                            firstPage.getNumberOfElements()
                    ),
                    () -> assertEquals(
                            2,
                            secondPage.getNumberOfElements()
                    ),
                    () -> assertTrue(firstPage.hasNext()),
                    () -> assertFalse(secondPage.hasNext())
            );

            assertMoney(
                    "400",
                    firstPage.getContent().get(0).amount()
            );
            assertMoney(
                    "300",
                    firstPage.getContent().get(1).amount()
            );
            assertMoney(
                    "200",
                    secondPage.getContent().get(0).amount()
            );
            assertMoney(
                    "100",
                    secondPage.getContent().get(1).amount()
            );
        }

        @ParameterizedTest
        @EnumSource(HistoryViewer.class)
        public void shouldReturnEmptyPage_whenNoTransactionsMatch(
                HistoryViewer viewer
        ) {
            Page<TransactionResponse> result = history(
                    viewer,
                    SENDER_NUMBER,
                    USER_ID,
                    new TransactionFilter(
                            new BigDecimal("1000"),
                            null,
                            null,
                            null
                    ),
                    PageRequest.of(0, 10)
            );

            assertTrue(result.isEmpty());
            assertEquals(0L, result.getTotalElements());
        }
    }
}