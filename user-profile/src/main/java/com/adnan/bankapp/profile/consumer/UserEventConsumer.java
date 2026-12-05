package com.adnan.bankapp.profile.consumer;

import com.adnan.bankapp.profile.service.ProfileService;
import com.bankapp.common.enums.UserStatus;
import com.bankapp.common.event.ChangeStatusEvent;
import com.bankapp.common.event.UserApplicationRejectedEvent;
import com.bankapp.common.event.UserApprovedEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class UserEventConsumer {

    private final ProfileService profileService;

    @KafkaListener(topics = "change.status")
    public void changeStatus(ChangeStatusEvent event){
        profileService.changeStatus(event.userId(), event.status());
    }

}
