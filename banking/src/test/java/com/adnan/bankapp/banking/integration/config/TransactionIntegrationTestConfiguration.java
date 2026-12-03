package com.adnan.bankapp.banking.integration.config;


import com.adnan.bankapp.banking.account.entity.AccountType;
import com.adnan.bankapp.banking.account.entity.BankAccount;
import com.adnan.bankapp.banking.account.repository.AccountRepository;
import com.adnan.bankapp.banking.account.repository.AccountTypeRepository;
import com.adnan.bankapp.banking.account.service.AccountService;
import com.adnan.bankapp.banking.transaction.entity.Transaction;
import com.adnan.bankapp.banking.transaction.repository.TransactionRepository;
import com.adnan.bankapp.banking.transaction.service.TransactionService;
import com.adnan.bankapp.banking.transaction.util.TransactionValidator;
import com.adnan.bankapp.banking.util.CommonAccountUtil;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.PostgreSQLContainer;



@Configuration(proxyBeanMethods = false)
@EnableAutoConfiguration
@EntityScan(basePackageClasses = {
        Transaction.class,
        BankAccount.class,
        AccountType.class
})
@EnableJpaRepositories(basePackageClasses = {
        TransactionRepository.class,
        AccountRepository.class,
        AccountTypeRepository.class
})
@Import({
        TransactionService.class,
        AccountService.class,
        CommonAccountUtil.class,
        TransactionValidator.class
})
public class TransactionIntegrationTestConfiguration {

    @Bean
    @ServiceConnection
    public PostgreSQLContainer<?> postgresContainer() {
        return new PostgreSQLContainer<>("postgres:16")
                .withDatabaseName("banking_transaction_test")
                .withUsername("test")
                .withPassword("test");
    }

    @Bean
    @ServiceConnection(name = "redis")
    public GenericContainer<?> redisContainer() {
        return new GenericContainer<>("redis:8.2-alpine")
                .withExposedPorts(6379);
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        // Matches the encoder supplied for your banking module.
        return new BCryptPasswordEncoder(6);
    }
}