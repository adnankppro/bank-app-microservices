package com.bankapp.common.event;

import com.bankapp.common.enums.UserStatus;

public record ChangeStatusEvent(Long userId, String email, UserStatus status) {
}
