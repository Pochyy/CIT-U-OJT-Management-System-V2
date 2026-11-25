package com.citu.ojt.notification.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    private final ObjectProvider<JavaMailSender> mailSender;
    private final boolean enabled;
    private final String from;
    private final boolean development;

    public EmailService(
            ObjectProvider<JavaMailSender> mailSender,
            @Value("${app.mail.enabled:false}") boolean enabled,
            @Value("${app.mail.from:no-reply@citu.edu}") String from,
            Environment environment
    ) {
        this.mailSender = mailSender;
        this.enabled = enabled;
        this.from = from;
        this.development = environment.acceptsProfiles(Profiles.of("dev"));
    }

    public void send(String to, String subject, String body) {
        if (to == null || to.isBlank()) {
            return;
        }
        if (!enabled) {
            if (development) {
                // Local/demo mail is disabled; surface the link so the flow can still be completed.
                log.info("DEV email to {} | {} | {}", to, subject, body);
            } else {
                log.debug("Email disabled; skipped '{}' to {}", subject, to);
            }
            return;
        }

        JavaMailSender sender = mailSender.getIfAvailable();
        if (sender == null) {
            log.warn("Email enabled but no SMTP sender is configured; skipped '{}' to {}", subject, to);
            return;
        }

        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(from);
            message.setTo(to);
            message.setSubject(subject);
            message.setText(body);
            sender.send(message);
        } catch (RuntimeException ex) {
            log.warn("Unable to send email '{}' to {}: {}", subject, to, ex.getMessage());
        }
    }
}
