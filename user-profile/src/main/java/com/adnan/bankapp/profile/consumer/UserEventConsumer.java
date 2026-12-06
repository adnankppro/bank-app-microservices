package com.adnan.bankapp.profile.consumer;

import com.adnan.bankapp.profile.service.ProfileService;
import com.bankapp.common.dto.CreateProfileRequest;
import com.bankapp.common.event.ChangeStatusEvent;
import com.bankapp.common.event.CreateProfileEvent;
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

    @KafkaListener(topics = "create.profile")
    public void createProfile(CreateProfileEvent event){
        profileService.create(new CreateProfileRequest(event.id(), event.name(), event.email(), event.address(), event.dateOfBirth(), event.branchCode(), event.status()));
    }
}
