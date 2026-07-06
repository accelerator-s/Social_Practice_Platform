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
        if (!properties.enabled()) return;
        if (isBlank(properties.from())) {
            throw new EmailSendException("Email sender address is not configured");
        }

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(properties.from());
        message.setTo(to);
        message.setSubject("社会实践平台邮箱验证码");
        message.setText("你的社会实践平台邮箱验证码是：" + code + "\n\n" +
            "验证码有效期为 " + ttl.toMinutes() + " 分钟。若非本人操作，请忽略此邮件。");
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