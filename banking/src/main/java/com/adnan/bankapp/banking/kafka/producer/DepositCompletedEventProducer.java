package com.adnan.bankapp.banking.kafka.producer;

import com.bankapp.common.event.DepositCompletedEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class DepositCompletedEventProducer {

    private final KafkaTemplate<String, DepositCompletedEvent> kafkaTemplate;

    public void publish(DepositCompletedEvent event){
        kafkaTemplate.send("deposit.completed", event);
    }
}
