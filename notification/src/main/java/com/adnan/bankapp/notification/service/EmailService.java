package com.adnan.bankapp.notification.service;

import com.bankapp.common.event.*;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class EmailService {

    private final JavaMailSender javaMailSender;
    private final EmailTemplateService emailTemplateService;

    public void sendOtpMail(OtpGeneratedEvent event) {
        sendHtmlEmail(
                event.email(),
                "OTP for Password Generation",
                emailTemplateService.otpMail(event)
        );
    }

    public void sendRegisterSuccessfulMail(RegisterSuccessfulEvent event) {
        sendHtmlEmail(
                event.email(),
                "Registration Successful",
                emailTemplateService.registerSuccessful(event)
        );
    }

    public void sendUserApprovedMail(UserApprovedEvent event) {
        sendHtmlEmail(
                event.email(),
                "Your Account Has Been Approved!",
                emailTemplateService.userApproved(event)
        );
    }

    public void sendUserRejectedMail(UserApplicationRejectedEvent event) {
        sendHtmlEmail(
                event.email(),
                "Application Status Update",
                emailTemplateService.userRejected(event)
        );
    }

    public void sendTransactionNotifications(TransactionCompletedEvent event) {

        // Sender notification
        sendHtmlEmail(
                event.senderEmail(),
                "Money Transfer Successful",
                emailTemplateService.transactionSent(event)
        );

        // Receiver notification
        sendHtmlEmail(
                event.receiverEmail(),
                "Money Received Successfully",
                emailTemplateService.transactionReceived(event)
        );
    }

    public void sendDepositNotification(DepositCompletedEvent event) {
        sendHtmlEmail(
                event.email(),
                "Deposit Successful",
                emailTemplateService.depositCompleted(event)
        );
    }

    private void sendHtmlEmail(String to, String subject, String htmlContent) {
        try {
            MimeMessage message = javaMailSender.createMimeMessage();

            MimeMessageHelper helper =
                    new MimeMessageHelper(message, false, "UTF-8");

            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(htmlContent, true);

            javaMailSender.send(message);

        } catch (MessagingException e) {
            throw new IllegalStateException(
                    "Failed to prepare email for: " + to, e
            );
        }
    }
}
