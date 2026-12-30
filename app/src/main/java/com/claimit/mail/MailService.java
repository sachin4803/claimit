package com.claimit.mail;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionalEventListener;

/** Sends emails in the background. Without mail settings the app still works and only notes the subject. */
@Service
public class MailService {

    private static final Logger log = LoggerFactory.getLogger(MailService.class);

    private final ObjectProvider<JavaMailSender> sender;
    private final String from;
    private final String baseUrl;

    public MailService(ObjectProvider<JavaMailSender> sender, @Value("${claimit.mail-from}") String from,
                       @Value("${claimit.base-url}") String baseUrl) {
        this.sender = sender;
        this.from = from;
        this.baseUrl = baseUrl;
    }

    @Async
    @TransactionalEventListener(fallbackExecution = true)
    public void send(Mail mail) {
        JavaMailSender mailSender = sender.getIfAvailable();
        if (mailSender == null) {
            log.info("Email is not set up. Not sent: {}", mail.subject());
            return;
        }
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(mail.to());
        message.setSubject(mail.subject());
        message.setText(mail.text() + "\n\nOpen ClaimIt: " + baseUrl + "/my-reports"
                + "\n\nNever pay anyone in advance or share a bank OTP to get an item back.");
        try {
            mailSender.send(message);
        } catch (MailException e) {
            // The same news is on the website, so a failed email must not stop anything else.
            log.warn("Could not send email: {}", mail.subject(), e);
        }
    }
}
