package com.sjtu.support.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.bootstrap")
public record BootstrapProperties(
    boolean enabled,
    String email,
    String password,
    String name,
    String studentId
) {
}
