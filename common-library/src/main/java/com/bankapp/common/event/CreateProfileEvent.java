package com.bankapp.common.event;

import com.bankapp.common.enums.UserStatus;

import java.time.LocalDate;

public record CreateProfileEvent(
        Long id,
        String name,
        String email,
        String address,
        LocalDate dateOfBirth,
        String branchCode,
        UserStatus status
) {
}
