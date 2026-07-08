package com.sjtu.support.email;

import com.sjtu.support.config.SmtpEmailProperties;
import java.time.Duration;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailSender {

    private final JavaMailSender mailSender;
    private final SmtpEmailProperties properties;

    public EmailSender(JavaMailSender mailSender, SmtpEmailProperties properties) {
        this.mailSender = mailSender;
        this.properties = properties;
    }

    public void sendRegisterVerificationCode(String to, String code, Duration ttl) {
        sendCode(
            "\u793e\u4f1a\u5b9e\u8df5\u5e73\u53f0\u90ae\u7bb1\u9a8c\u8bc1\u7801",
            "\u4f60\u7684\u793e\u4f1a\u5b9e\u8df5\u5e73\u53f0\u90ae\u7bb1\u9a8c\u8bc1\u7801\u662f\uff1a",
            to,
            code,
            ttl
        );
    }

    public void sendPasswordResetCode(String to, String code, Duration ttl) {
        sendCode(
            "\u793e\u4f1a\u5b9e\u8df5\u5e73\u53f0\u5bc6\u7801\u91cd\u7f6e\u9a8c\u8bc1\u7801",
            "\u4f60\u7684\u793e\u4f1a\u5b9e\u8df5\u5e73\u53f0\u5bc6\u7801\u91cd\u7f6e\u9a8c\u8bc1\u7801\u662f\uff1a",
            to,
            code,
            ttl
        );
    }

    private void sendCode(String subject, String prefix, String recipient, String code, Duration ttl) {
        if (!properties.enabled()) return;
        if (isBlank(properties.from())) {
            throw new EmailSendException("Email sender address is not configured");
        }

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(properties.from());
        message.setTo(recipient);
        message.setSubject(subject);
        message.setText(prefix + code + "\n\n" +
            "\u9a8c\u8bc1\u7801\u6709\u6548\u671f\u4e3a " + ttl.toMinutes() +
            " \u5206\u949f\u3002\u82e5\u975e\u672c\u4eba\u64cd\u4f5c\uff0c\u8bf7\u5ffd\u7565\u6b64\u90ae\u4ef6\u3002");
        try {
            mailSender.send(message);
        } catch (MailException e) {
            throw new EmailSendException("Failed to send verification email", e);
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}