package com.adnan.bankapp.profile.initializer;

import com.adnan.bankapp.profile.repository.ProfileRepository;
import com.adnan.bankapp.profile.service.ProfileService;
import com.bankapp.common.dto.CreateProfileRequest;
import com.bankapp.common.enums.UserStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

@Component
@RequiredArgsConstructor
public class SuperAdminInitializer implements CommandLineRunner {

    private final ProfileService profileService;
    private final ProfileRepository profileRepository;
    @Value("${app.super-admin.mail}")
    private String superAdminMail;

    @Override
    public void run(String... args) throws Exception {
        if (profileRepository.count()==0) {
            profileService.create(new CreateProfileRequest(1L, "SUPER_ADMIN", superAdminMail, "NO_ADDRESS_FOR_ADMIN", LocalDate.of(2000, 1, 1), "NO_CODE_FOR_ADMIN", UserStatus.ACTIVE));
        }
    }
}
