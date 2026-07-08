package com.sjtu.support.security;

import com.sjtu.auth.domain.AuthSession;
import com.sjtu.auth.repository.AuthSessionRepository;
import com.sjtu.user.domain.User;
import com.sjtu.user.domain.UserStatus;
import jakarta.servlet.http.HttpServletRequest;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TokenService {

    private final AuthProperties properties;
    private final AuthSessionRepository sessions;
    private final SecureRandom random = new SecureRandom();

    public TokenService(AuthProperties properties, AuthSessionRepository sessions) {
        this.properties = properties;
        this.sessions = sessions;
    }

    @Transactional
    public String createSession(User user, HttpServletRequest request) {
        String token = randomToken();
        Instant now = Instant.now();

        AuthSession session = new AuthSession();
        session.setUser(user);
        session.setTokenHash(hash(token));
        session.setCreatedAt(now);
        session.setLastSeenAt(now);
        session.setExpiresAt(now.plus(properties.tokenTtl()));
        session.setIpAddress(request.getRemoteAddr());
        session.setUserAgent(limit(request.getHeader("User-Agent"), 300));
        sessions.save(session);
        return token;
    }

    @Transactional
    public Optional<AuthenticatedUser> authenticate(String token) {
        if (token == null || token.isBlank()) return Optional.empty();
        Instant now = Instant.now();
        return sessions.findByTokenHash(hash(token))
            .filter(session -> session.getRevokedAt() == null)
            .filter(session -> session.getExpiresAt().isAfter(now))
            .filter(session -> session.getUser().getStatus() == UserStatus.ACTIVE)
            .map(session -> {
                session.setLastSeenAt(now);
                return AuthenticatedUser.from(session.getUser());
            });
    }

    @Transactional
    public void revoke(String token) {
        if (token == null || token.isBlank()) return;
        sessions.findByTokenHash(hash(token)).ifPresent(session -> {
            if (session.getRevokedAt() == null) {
                session.setRevokedAt(Instant.now());
            }
        });
    }

    @Transactional
    public void revokeUserSessions(Long userId) {
        if (userId == null) return;
        sessions.revokeActiveSessionsByUserId(userId, Instant.now());
    }

    @Transactional
    public void revokeOtherUserSessions(Long userId, String currentToken) {
        if (userId == null) return;
        if (currentToken == null || currentToken.isBlank()) {
            revokeUserSessions(userId);
            return;
        }
        sessions.revokeOtherActiveSessionsByUserId(userId, hash(currentToken), Instant.now());
    }

    public String hash(String token) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is unavailable", e);
        }
    }

    private String randomToken() {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String limit(String value, int max) {
        if (value == null || value.length() <= max) return value;
        return value.substring(0, max);
    }
}