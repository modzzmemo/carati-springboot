package com.carati.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

/**
 * SMTP: sends one email with Spring's JavaMailSender.
 *
 * Spring Boot only creates a JavaMailSender when spring.mail.host is set, so it is asked for through
 * ObjectProvider (which may be empty) instead of being injected directly. When email is switched off
 * (carati.mail.enabled=false, the default) the email is written to the console log instead,
 * so the whole app works without an SMTP server.
 */
@Component
public class MailGateway {

    private static final Logger log = LoggerFactory.getLogger(MailGateway.class);

    private final ObjectProvider<JavaMailSender> mailSender;
    private final boolean enabled;
    private final String from;

    public MailGateway(ObjectProvider<JavaMailSender> mailSender,
                       @Value("${carati.mail.enabled:false}") boolean enabled,
                       @Value("${carati.mail.from}") String from) {
        this.mailSender = mailSender;
        this.enabled = enabled;
        this.from = from;
    }

    public void send(String to, String subject, String body) {
        if (to == null || to.isBlank()) {
            log.info("[email] skipped '{}': no email address", subject);
            return;
        }
        JavaMailSender sender = mailSender.getIfAvailable();
        if (!enabled || sender == null) {
            log.info("""
                    [email - not sent, SMTP is off] on thread {}
                    To: {}
                    Subject: {}
                    {}""", Thread.currentThread().getName(), to, subject, body);
            return;
        }
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(from);
            message.setTo(to);
            message.setSubject(subject);
            message.setText(body);
            sender.send(message);
            log.info("[email] sent '{}' to {} on thread {}", subject, to, Thread.currentThread().getName());
        } catch (Exception e) {
            // An email that fails must never undo a reservation: log it and carry on.
            log.warn("[email] could not send '{}' to {}: {}", subject, to, e.getMessage());
        }
    }
}
