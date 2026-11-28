package com.adnan.bankapp.banking.integration.config;


import com.adnan.bankapp.banking.account.entity.AccountType;
import com.adnan.bankapp.banking.account.entity.BankAccount;
import com.adnan.bankapp.banking.account.mapper.AccountMapper;
import com.adnan.bankapp.banking.account.repository.AccountRepository;
import com.adnan.bankapp.banking.account.repository.AccountTypeRepository;
import com.adnan.bankapp.banking.account.service.AccountService;
import com.adnan.bankapp.banking.account.util.AccountNumberGenerator;
import com.adnan.bankapp.banking.transaction.entity.Transaction;
import com.adnan.bankapp.banking.transaction.repository.TransactionRepository;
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
        BankAccount.class,
        AccountType.class,
        Transaction.class
})
@EnableJpaRepositories(basePackageClasses = {
        AccountRepository.class,
        AccountTypeRepository.class,
        TransactionRepository.class
})
@Import({
        AccountService.class,
        AccountMapper.class,
        AccountNumberGenerator.class,
        CommonAccountUtil.class
})
public class AccountIntegrationTestConfiguration {

    @Bean
    @ServiceConnection
    public PostgreSQLContainer<?> postgresContainer() {
        return new PostgreSQLContainer<>("postgres:16")
                .withDatabaseName("banking_account_test")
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
        return new BCryptPasswordEncoder(6);
    }
}