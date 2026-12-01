package com.sjtu.support.security;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class SecurityAuditLogger {

    private static final Logger log = LoggerFactory.getLogger(SecurityAuditLogger.class);

    public void registerAccepted(String email, String ip) {
        log.info("security_event=register_accepted account_hash={} ip={}", fingerprint(email), safe(ip));
    }

    public void emailVerified(String email, String ip) {
        log.info("security_event=email_verified account_hash={} ip={}", fingerprint(email), safe(ip));
    }

    public void loginSuccess(String email, String ip) {
        log.info("security_event=login_success account_hash={} ip={}", fingerprint(email), safe(ip));
    }

    public void loginFailure(String account, String ip, String reason) {
        log.info("security_event=login_failure account_hash={} ip={} reason={}", fingerprint(account), safe(ip), safe(reason));
    }

    public void requestLimited(String event, String keyType, String ip) {
        log.info("security_event={} key_type={} ip={}", safe(event), safe(keyType), safe(ip));
    }

    private String fingerprint(String value) {
        if (value == null || value.isBlank()) return "blank";
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            String hex = HexFormat.of().formatHex(digest.digest(value.trim().toLowerCase().getBytes(StandardCharsets.UTF_8)));
            return hex.substring(0, 16);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is unavailable", e);
        }
    }

    private String safe(String value) {
        if (value == null || value.isBlank()) return "unknown";
        return value.replace('\n', '_').replace('\r', '_');
    }
}