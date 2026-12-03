package com.adnan.bankapp.notification.consumer;

import com.adnan.bankapp.notification.service.EmailService;
import com.bankapp.common.event.*;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class NotificationConsumer {

    private final EmailService emailService;

    @KafkaListener(topics = "otp.generated")
    public void sendOtpNotification(OtpGeneratedEvent event){
        emailService.sendOtpMail(event);
    }

    @KafkaListener(topics = "register.successful")
    public void registerSuccessful(RegisterSuccessfulEvent event){
        emailService.sendRegisterSuccessfulMail(event);
    }

    @KafkaListener(topics = "user.approved")
    public void userApproved(UserApprovedEvent event){
        emailService.sendUserApprovedMail(event);
    }

    @KafkaListener(topics = "user.rejected")
    public void userRejected(UserApplicationRejectedEvent event){
        emailService.sendUserRejectedMail(event);
    }

    @KafkaListener(topics = "transaction.completed")
    public void transactionCompleted(TransactionCompletedEvent event) {
        emailService.sendTransactionNotifications(event);
    }

    @KafkaListener(topics = "deposit.completed")
    public void moneyDeposited(DepositCompletedEvent event) {
        emailService.sendDepositNotification(event);
    }

}
