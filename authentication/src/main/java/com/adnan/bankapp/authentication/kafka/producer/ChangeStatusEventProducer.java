package com.adnan.bankapp.authentication.kafka.producer;

import com.bankapp.common.event.ChangeStatusEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@RequiredArgsConstructor
@Component
public class ChangeStatusEventProducer {

    private final KafkaTemplate<String, ChangeStatusEvent> kafkaTemplate;

    public void publish(ChangeStatusEvent event){
        kafkaTemplate.send("change.status", event);
    }

}
