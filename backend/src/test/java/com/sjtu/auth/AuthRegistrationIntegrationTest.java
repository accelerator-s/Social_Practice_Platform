package com.sjtu.auth;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.sjtu.auth.domain.EmailVerificationCode;
import com.sjtu.support.security.AuthCleanupResult;
import com.sjtu.user.domain.Role;
import com.sjtu.user.domain.User;
import com.sjtu.user.domain.UserStatus;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.annotation.Transactional;

// 注册、邮箱验证码与认证数据清理。
class AuthRegistrationIntegrationTest extends AuthIntegrationTestSupport {

    @Test
    void registerCreatesStudentWithoutStudentIdAndEmailsVerificationCode() throws Exception {
        HttpResponse<String> response = register("student@sjtu.edu.cn", REGISTER_PASSWORD, REGISTER_PASSWORD);
        JsonNode body = json(response);

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(body.get("ok").asBoolean()).isTrue();
        assertThat(body.get("email").asText()).isEqualTo("student@sjtu.edu.cn");
        assertThat(body.get("emailVerified").asBoolean()).isFalse();
        assertThat(body.has("devVerificationCode")).isFalse();
        assertThat(lastEmailMessage().getTo()).containsExactly("student@sjtu.edu.cn");
        assertThat(lastEmailCode()).matches("\\d{6}");

        User user = users.findByEmailIgnoreCase("student@sjtu.edu.cn").orElseThrow();
        assertThat(user.getRole()).isEqualTo(Role.STUDENT);
        assertThat(user.getStatus()).isEqualTo(UserStatus.ACTIVE);
        assertThat(user.isEmailVerified()).isFalse();
        assertThat(user.getStudentId()).isNull();
    }

    @Test
    void registerAgainForUnverifiedEmailOnlyResendsCode() throws Exception {
        HttpResponse<String> firstRegister = register("student@sjtu.edu.cn", REGISTER_PASSWORD, REGISTER_PASSWORD);
        assertThat(firstRegister.statusCode()).isEqualTo(200);
        String oldCode = lastEmailCode();

        HttpResponse<String> secondRegister = register("student@sjtu.edu.cn", UPDATED_REGISTER_PASSWORD, UPDATED_REGISTER_PASSWORD);
        String newCode = lastEmailCode();

        assertThat(secondRegister.statusCode()).isEqualTo(200);
        assertThat(users.count()).isEqualTo(1);
        User user = users.findByEmailIgnoreCase("student@sjtu.edu.cn").orElseThrow();
        // 注册阶段不再收姓名，重复注册也不动已有字段
        assertThat(user.getName()).isEmpty();
        assertThat(passwordEncoder.matches(REGISTER_PASSWORD, user.getPasswordHash())).isTrue();
        assertThat(passwordEncoder.matches(UPDATED_REGISTER_PASSWORD, user.getPasswordHash())).isFalse();
        assertThat(verifyEmail("student@sjtu.edu.cn", oldCode).statusCode()).isEqualTo(400);
        assertThat(verifyEmail("student@sjtu.edu.cn", newCode).statusCode()).isEqualTo(200);
        assertThat(login("student@sjtu.edu.cn", REGISTER_PASSWORD).statusCode()).isEqualTo(200);
    }

    @Test
    void registerRejectsWeakPassword() throws Exception {
        HttpResponse<String> response = register("student@sjtu.edu.cn", "password", "password");
        JsonNode body = json(response);

        assertThat(response.statusCode()).isEqualTo(400);
        assertThat(body.get("error").asText()).isEqualTo("PASSWORD_WEAK");
    }

    @Test
    void registerRejectsNonSjtuEmail() throws Exception {
        HttpResponse<String> response = register("student@example.com", REGISTER_PASSWORD, REGISTER_PASSWORD);
        JsonNode body = json(response);

        assertThat(response.statusCode()).isEqualTo(400);
        assertThat(body.get("error").asText()).isEqualTo("INVALID_EMAIL_DOMAIN");
    }

    @Test
    void registerRejectsSjtuSubdomainEmail() throws Exception {
        HttpResponse<String> response = register("student@school.sjtu.edu.cn", REGISTER_PASSWORD, REGISTER_PASSWORD);
        JsonNode body = json(response);

        assertThat(response.statusCode()).isEqualTo(400);
        assertThat(body.get("error").asText()).isEqualTo("INVALID_EMAIL_DOMAIN");
    }

    @Test
    void registerRejectsDuplicateVerifiedEmail() throws Exception {
        createUser("student@sjtu.edu.cn", "5190379001", Role.STUDENT, UserStatus.ACTIVE, true);

        HttpResponse<String> response = register("student@sjtu.edu.cn", REGISTER_PASSWORD, REGISTER_PASSWORD);

        assertThat(response.statusCode()).isEqualTo(409);
        assertThat(json(response).get("error").asText()).isEqualTo("EMAIL_ALREADY_USED");
    }

    @Test
    void registerRejectsDuplicateStudentIdWhenProvided() throws Exception {
        createUser("student@sjtu.edu.cn", "5190379001", Role.STUDENT, UserStatus.ACTIVE, false);

        HttpResponse<String> response = register("5190379001", "other@sjtu.edu.cn", REGISTER_PASSWORD, REGISTER_PASSWORD);

        assertThat(response.statusCode()).isEqualTo(409);
        assertThat(json(response).get("error").asText()).isEqualTo("STUDENT_ID_ALREADY_USED");
    }

    @Test
    void registerRejectsPasswordMismatch() throws Exception {
        HttpResponse<String> response = register("student@sjtu.edu.cn", REGISTER_PASSWORD, "Pass4321");
        JsonNode body = json(response);

        assertThat(response.statusCode()).isEqualTo(400);
        assertThat(body.get("error").asText()).isEqualTo("PASSWORD_MISMATCH");
    }

    @Test
    void registerRequestsAreRateLimited() throws Exception {
        assertThat(register("one@sjtu.edu.cn", REGISTER_PASSWORD, REGISTER_PASSWORD).statusCode()).isEqualTo(200);
        assertThat(register("two@sjtu.edu.cn", REGISTER_PASSWORD, REGISTER_PASSWORD).statusCode()).isEqualTo(200);

        HttpResponse<String> response = register("three@sjtu.edu.cn", REGISTER_PASSWORD, REGISTER_PASSWORD);

        assertThat(response.statusCode()).isEqualTo(429);
        assertThat(json(response).get("error").asText()).isEqualTo("REGISTER_RATE_LIMITED");
    }

    @Test
    void verifyEmailMarksUserVerified() throws Exception {
        register("student@sjtu.edu.cn", REGISTER_PASSWORD, REGISTER_PASSWORD);
        String code = lastEmailCode();

        HttpResponse<String> response = verifyEmail("student@sjtu.edu.cn", code);
        JsonNode body = json(response);

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(body.get("ok").asBoolean()).isTrue();
        assertThat(body.get("emailVerified").asBoolean()).isTrue();
        assertThat(body.has("setupCode")).isFalse();
        assertThat(users.findByEmailIgnoreCase("student@sjtu.edu.cn").orElseThrow().isEmailVerified()).isTrue();
    }

    @Test
    void verifyEmailRejectsWrongCode() throws Exception {
        register("student@sjtu.edu.cn", REGISTER_PASSWORD, REGISTER_PASSWORD);

        HttpResponse<String> response = verifyEmail("student@sjtu.edu.cn", "000000");
        JsonNode body = json(response);

        assertThat(response.statusCode()).isEqualTo(400);
        assertThat(body.get("error").asText()).isEqualTo("INVALID_VERIFICATION_CODE");
    }

    @Test
    void verifyEmailRejectsNonAsciiOrMalformedCode() throws Exception {
        assertThat(verifyEmail("student@sjtu.edu.cn", "12345").statusCode()).isEqualTo(400);
        assertThat(verifyEmail("student@sjtu.edu.cn", "12345a").statusCode()).isEqualTo(400);
        assertThat(verifyEmail("student@sjtu.edu.cn", "１２３４５６").statusCode()).isEqualTo(400);
        assertThat(verifyEmail("student@sjtu.edu.cn", " 123456").statusCode()).isEqualTo(400);
    }

    @Test
    void verifyEmailRejectsExpiredCode() throws Exception {
        createUser("student@sjtu.edu.cn", null, Role.STUDENT, UserStatus.ACTIVE, false);
        verificationCodes.save(verificationCode("student@sjtu.edu.cn", Instant.now().minusSeconds(1), null));

        HttpResponse<String> response = verifyEmail("student@sjtu.edu.cn", "123456");

        assertThat(response.statusCode()).isEqualTo(400);
        assertThat(json(response).get("error").asText()).isEqualTo("INVALID_VERIFICATION_CODE");
    }

    @Test
    @Transactional
    void verificationCodeCanBeConsumedOnlyOnce() {
        EmailVerificationCode code = verificationCodes.saveAndFlush(
            verificationCode("student@sjtu.edu.cn", Instant.now().plus(Duration.ofMinutes(15)), null)
        );
        Instant now = Instant.now();

        assertThat(verificationCodes.consumeCodeIfActive(code.getId(), now, now)).isEqualTo(1);
        assertThat(verificationCodes.consumeCodeIfActive(code.getId(), now, now)).isZero();
    }

    @Test
    void verifyEmailAttemptsAreRateLimited() throws Exception {
        register("student@sjtu.edu.cn", REGISTER_PASSWORD, REGISTER_PASSWORD);
        String code = lastEmailCode();

        assertThat(verifyEmail("student@sjtu.edu.cn", "000000").statusCode()).isEqualTo(400);
        assertThat(verifyEmail("student@sjtu.edu.cn", "111111").statusCode()).isEqualTo(400);

        HttpResponse<String> response = verifyEmail("student@sjtu.edu.cn", code);

        assertThat(response.statusCode()).isEqualTo(429);
        assertThat(json(response).get("error").asText()).isEqualTo("EMAIL_VERIFICATION_RATE_LIMITED");
    }

    @Test
    void cleanupRemovesExpiredAuthDataButKeepsActiveData() {
        Instant now = Instant.now();
        User user = createUser("cleanup@sjtu.edu.cn", "5190379002", Role.STUDENT, UserStatus.ACTIVE, true);

        verificationCodes.save(verificationCode("expired@sjtu.edu.cn", now.minus(Duration.ofHours(2)), null));
        verificationCodes.save(verificationCode("consumed@sjtu.edu.cn", now.plus(Duration.ofMinutes(15)), now.minus(Duration.ofHours(2))));
        verificationCodes.save(verificationCode("fresh@sjtu.edu.cn", now.plus(Duration.ofMinutes(15)), null));

        sessions.save(session(user, "a".repeat(64), now.minus(Duration.ofHours(2)), null));
        sessions.save(session(user, "b".repeat(64), now.plus(Duration.ofDays(1)), now.minus(Duration.ofHours(2))));
        sessions.save(session(user, "c".repeat(64), now.plus(Duration.ofDays(1)), null));

        insertRateLimit("old-open", now.minus(Duration.ofHours(2)), null);
        insertRateLimit("old-lock", now.minus(Duration.ofHours(2)), now.minus(Duration.ofMinutes(10)));
        insertRateLimit("active-lock", now.minus(Duration.ofHours(2)), now.plus(Duration.ofMinutes(10)));
        insertRateLimit("fresh-open", now.minus(Duration.ofMinutes(10)), null);

        AuthCleanupResult result = cleanupService.cleanupExpiredAuthData();

        assertThat(result.verificationCodes()).isEqualTo(2);
        assertThat(result.sessions()).isEqualTo(2);
        assertThat(result.rateLimits()).isEqualTo(2);
        assertThat(verificationCodes.findAll()).extracting(EmailVerificationCode::getEmail)
            .containsExactly("fresh@sjtu.edu.cn");
        assertThat(sessions.findAll()).hasSize(1);
        assertThat(jdbcTemplate.queryForList("select rate_key from security_rate_limits", String.class))
            .containsExactlyInAnyOrder("active-lock", "fresh-open");
    }
}
