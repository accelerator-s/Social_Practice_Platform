package com.sjtu.support.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.email.verification")
public record EmailVerificationProperties(
    Duration codeTtl,
    boolean devCodeResponse
) {
    private static final Duration MIN_CODE_TTL = Duration.ofMinutes(1);
    private static final Duration MAX_CODE_TTL = Duration.ofMinutes(30);

    public EmailVerificationProperties {
        if (codeTtl == null || codeTtl.compareTo(MIN_CODE_TTL) < 0 || codeTtl.compareTo(MAX_CODE_TTL) > 0) {
            throw new IllegalArgumentException("验证码有效期必须在 1 到 30 分钟之间");
        }
    }
}
