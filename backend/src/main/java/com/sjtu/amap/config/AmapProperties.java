package com.sjtu.amap.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.amap")
public record AmapProperties(
    String securityCode,
    String restHost,
    String styleHost,
    String vectorHost
) {
}
