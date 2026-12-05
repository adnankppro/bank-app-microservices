package com.adnan.bankapp.authentication.kafka.producer;

import com.bankapp.common.event.CreateProfileEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@RequiredArgsConstructor
@Component
public class CreateProfileEventProducer {

    private final KafkaTemplate<String, CreateProfileEvent> kafkaTemplate;

    public void publish(CreateProfileEvent event){
        kafkaTemplate.send("create.profile", event);
    }

}
