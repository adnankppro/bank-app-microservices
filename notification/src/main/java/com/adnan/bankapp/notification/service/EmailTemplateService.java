package com.adnan.bankapp.notification.service;

import com.bankapp.common.event.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

@Service
@RequiredArgsConstructor
public class EmailTemplateService {

    private final TemplateEngine templateEngine;

    public String otpMail(OtpGeneratedEvent event) {
        Context context = new Context();
        context.setVariable("otp", event.otp());

        return templateEngine.process("otp", context);
    }

    public String registerSuccessful(RegisterSuccessfulEvent event) {
        Context context = new Context();
        context.setVariable("name", event.name());

        return templateEngine.process("register", context);
    }

    public String userApproved(UserApprovedEvent event) {
        Context context = new Context();
        context.setVariable("name", "User");

        return templateEngine.process("approved", context);
    }

    public String userRejected(UserApplicationRejectedEvent event) {
        Context context = new Context();
        context.setVariable("name", "User");

        return templateEngine.process("rejected", context);
    }

    public String transactionSent(TransactionCompletedEvent event) {
        Context context = new Context();

        context.setVariable("senderName", event.senderName());
        context.setVariable("receiverName", event.receiverName());
        context.setVariable("receiverAccountNumber", event.receiverAccountNumber());
        context.setVariable("amount", event.amount());
        context.setVariable("transactionDate", event.transactionDate());

        return templateEngine.process("transaction-sent", context);
    }

    public String transactionReceived(TransactionCompletedEvent event) {
        Context context = new Context();

        context.setVariable("receiverName", event.receiverName());
        context.setVariable("senderName", event.senderName());
        context.setVariable("senderAccountNumber", event.senderAccountNumber());
        context.setVariable("amount", event.amount());
        context.setVariable("transactionDate", event.transactionDate());

        return templateEngine.process("transaction-received", context);
    }

    public String depositCompleted(DepositCompletedEvent event) {
        Context context = new Context();

        context.setVariable("name", event.accountHolderName());
        context.setVariable("accountNumber", event.maskedAccountNumber());
        context.setVariable("amount", event.amount());
        context.setVariable("depositDate", event.depositDate());

        return templateEngine.process("deposit", context);
    }
}
