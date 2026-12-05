package com.adnan.bankapp.authentication.listener;

import com.adnan.bankapp.authentication.kafka.producer.ChangeStatusEventProducer;
import com.adnan.bankapp.authentication.kafka.producer.CreateProfileEventProducer;
import com.bankapp.common.event.ChangeStatusEvent;
import com.bankapp.common.event.CreateProfileEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
public class AccountEventListener {

    private final ChangeStatusEventProducer changeStatusEventProducer;
    private final CreateProfileEventProducer createProfileEventProducer;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    @Async
    public void changeStatus(ChangeStatusEvent event){
        changeStatusEventProducer.publish(event);
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    @Async
    public void createProfile(CreateProfileEvent event){
        createProfileEventProducer.publish(event);
    }

}
