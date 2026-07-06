package com.sjtu.support.security;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.auth")
public record AuthProperties(
    String tokenCookieName,
    boolean cookieSecure,
    Duration tokenTtl
) {
}