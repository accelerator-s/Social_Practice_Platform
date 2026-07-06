package com.sjtu.support.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.email.verification")
public record EmailVerificationProperties(
    Duration codeTtl,
    boolean devCodeResponse
) {
}