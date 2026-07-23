package com.sjtu.support.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

// 客户端 IP 解析配置。仅当部署在会覆盖 X-Forwarded-For 的可信反代之后，才置 trust-forwarded-header=true。
@ConfigurationProperties(prefix = "app.security.client-ip")
public record ClientIpProperties(
    boolean trustForwardedHeader,
    String headerName
) {
    public ClientIpProperties {
        if (headerName == null || headerName.isBlank()) {
            headerName = "X-Forwarded-For";
        }
    }
}
