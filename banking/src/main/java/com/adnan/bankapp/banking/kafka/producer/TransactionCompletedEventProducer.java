package com.adnan.bankapp.banking.kafka.producer;

import com.bankapp.common.event.TransactionCompletedEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class TransactionCompletedEventProducer {

    private final KafkaTemplate<String, TransactionCompletedEvent> kafkaTemplate;

    public void publish(TransactionCompletedEvent event){
        kafkaTemplate.send("transaction.completed", event);
    }
}
