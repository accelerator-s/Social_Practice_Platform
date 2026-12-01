package com.sjtu.support.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.security.password")
public record PasswordPolicyProperties(
    int minLength,
    int maxLength
) {
}