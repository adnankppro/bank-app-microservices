package com.adnan.bankapp.banking.listner;


import com.adnan.bankapp.banking.kafka.producer.DepositCompletedEventProducer;
import com.adnan.bankapp.banking.kafka.producer.TransactionCompletedEventProducer;
import com.bankapp.common.event.DepositCompletedEvent;
import com.bankapp.common.event.TransactionCompletedEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
public class TransactionEventListener {

    private final DepositCompletedEventProducer depositCompletedEventProducer;
    private final TransactionCompletedEventProducer transactionCompletedEventProducer;

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void depositListener(DepositCompletedEvent event){
        depositCompletedEventProducer.publish(event);
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void transactionListener(TransactionCompletedEvent event){
        transactionCompletedEventProducer.publish(event);
    }
}
