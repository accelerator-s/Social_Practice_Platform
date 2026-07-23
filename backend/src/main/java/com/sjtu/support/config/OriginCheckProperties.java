package com.sjtu.support.config;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.security.origin-check")
public record OriginCheckProperties(
    boolean enabled,
    List<String> allowedOrigins
) {
    public OriginCheckProperties {
        if (allowedOrigins == null) {
            allowedOrigins = List.of();
        }
    }
}
