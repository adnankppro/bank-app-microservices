package com.adnan.bankapp.authentication.util;

import com.adnan.bankapp.authentication.entity.Credentials;
import com.adnan.bankapp.authentication.enums.Role;
import com.adnan.bankapp.authentication.repository.UserRepository;
import com.bankapp.common.enums.UserStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@RequiredArgsConstructor
@Component
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    @Value("${app.super-admin.mail}")
    private String superAdminMail;
    @Value("${app.super-admin.password}")
    private String superAdminPassword;

    @Override
    public void run(String... args) throws Exception {
        if(userRepository.count()==0){
            Credentials credentials = new Credentials(superAdminMail);
            credentials.setRole(Role.SUPER_ADMIN);
            credentials.setStatus(UserStatus.ACTIVE);
            credentials.setPassword(passwordEncoder.encode(superAdminPassword));
            userRepository.save(credentials);
        }
    }
}
