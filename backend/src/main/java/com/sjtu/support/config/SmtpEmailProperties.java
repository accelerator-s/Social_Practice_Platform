package com.sjtu.support.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.email.smtp")
public record SmtpEmailProperties(
    boolean enabled,
    String from
) {
}