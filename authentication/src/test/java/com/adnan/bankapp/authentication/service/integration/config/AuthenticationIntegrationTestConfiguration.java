package com.adnan.bankapp.authentication.service.integration.config;

import com.adnan.bankapp.authentication.configuration.RedisConfiguration;
import com.adnan.bankapp.authentication.configuration.SecurityConfiguration;
import com.adnan.bankapp.authentication.entity.Credentials;
import com.adnan.bankapp.authentication.entity.RefreshToken;
import com.adnan.bankapp.authentication.repository.RefreshTokenRepository;
import com.adnan.bankapp.authentication.repository.UserRepository;
import com.adnan.bankapp.authentication.security.MyUserDetailsService;
import com.adnan.bankapp.authentication.security.SecurityService;
import com.adnan.bankapp.authentication.service.AuthenticationService;
import com.adnan.bankapp.authentication.service.JwtService;
import com.adnan.bankapp.authentication.service.RefreshTokenService;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.PostgreSQLContainer;

// Add imports from your actual application packages:
//
// Credentials
// RefreshToken
// UserRepository
// RefreshTokenRepository
// AuthenticationService
// SecurityService
// JwtService
// RefreshTokenService
// MyUserDetailsService
// SecurityConfiguration
// RedisConfiguration

@Configuration(proxyBeanMethods = false)
@EnableAutoConfiguration
@EntityScan(basePackageClasses = {
        Credentials.class,
        RefreshToken.class
})
@EnableJpaRepositories(basePackageClasses = {
        UserRepository.class,
        RefreshTokenRepository.class
})
@Import({
        AuthenticationService.class,
        SecurityService.class,
        JwtService.class,
        RefreshTokenService.class,
        MyUserDetailsService.class,
        SecurityConfiguration.class,
        RedisConfiguration.class
})
public class AuthenticationIntegrationTestConfiguration {

    @Bean
    @ServiceConnection
    public PostgreSQLContainer<?> postgresContainer() {
        return new PostgreSQLContainer<>("postgres:16")
                .withDatabaseName("authentication_test")
                .withUsername("test")
                .withPassword("test")
                .withEnv("TZ", "Asia/Kolkata");
    }

    @Bean
    @ServiceConnection(name = "redis")
    public GenericContainer<?> redisContainer() {
        return new GenericContainer<>("redis:8.2-alpine")
                .withExposedPorts(6379);
    }
}