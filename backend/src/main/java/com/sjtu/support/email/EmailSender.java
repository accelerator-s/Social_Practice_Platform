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
            "社会实践平台邮箱验证码",
            "你的社会实践平台邮箱验证码是：",
            to,
            code,
            ttl
        );
    }

    public void sendPasswordResetCode(String to, String code, Duration ttl) {
        sendCode(
            "社会实践平台密码重置验证码",
            "你的社会实践平台密码重置验证码是：",
            to,
            code,
            ttl
        );
    }

    private void sendCode(String subject, String prefix, String recipient, String code, Duration ttl) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(properties.from());
        message.setTo(recipient);
        message.setSubject(subject);
        message.setText(prefix + code + "\n\n" +
            "验证码有效期为 " + ttl.toMinutes() +
            " 分钟。若非本人操作，请忽略此邮件。");
        try {
            mailSender.send(message);
        } catch (MailException e) {
            throw new EmailSendException("Failed to send verification email", e);
        }
    }
}