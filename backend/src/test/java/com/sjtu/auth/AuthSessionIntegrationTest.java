package com.sjtu.auth;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.sjtu.auth.domain.EmailVerificationCode;
import com.sjtu.user.domain.Role;
import com.sjtu.user.domain.UserStatus;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;

// 登录、登出、会话吊销、当前用户与密码重置/修改。
class AuthSessionIntegrationTest extends AuthIntegrationTestSupport {

    @Test
    void loginWithEmailCreatesSessionCookie() throws Exception {
        createUser("admin@sjtu.edu.cn", "0000000000", Role.SUPERADMIN, UserStatus.ACTIVE, true);

        HttpResponse<String> response = login("admin@sjtu.edu.cn", LOGIN_PASSWORD);
        JsonNode body = json(response);

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.headers().firstValue(HttpHeaders.SET_COOKIE)).hasValueSatisfying(
            value -> assertThat(value).contains("social-practice-auth-token=", "HttpOnly", "SameSite=Lax")
        );
        assertThat(body.get("ok").asBoolean()).isTrue();
        assertThat(body.at("/user/id").isNumber()).isTrue();
        assertThat(body.at("/user/role").asText()).isEqualTo("superadmin");
        assertThat(body.at("/user/status").asText()).isEqualTo("active");
    }

    @Test
    void studentIdCannotLogin() throws Exception {
        createUser("student@sjtu.edu.cn", "5190379001", Role.STUDENT, UserStatus.ACTIVE, true);

        HttpResponse<String> response = login("5190379001", LOGIN_PASSWORD);
        JsonNode body = json(response);

        assertThat(response.statusCode()).isEqualTo(401);
        assertThat(body.get("error").asText()).isEqualTo("UNAUTHORIZED");
    }

    @Test
    void netidLoginAppendsSjtuDomain() throws Exception {
        createUser("student@sjtu.edu.cn", "5190379001", Role.STUDENT, UserStatus.ACTIVE, true);

        HttpResponse<String> response = login("student", LOGIN_PASSWORD);

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(json(response).at("/user/role").asText()).isEqualTo("student");
    }

    @Test
    void bareSystemAccountLoginSkipsDomain() throws Exception {
        createUser("admin", null, Role.SUPERADMIN, UserStatus.ACTIVE, true);

        assertThat(login("admin", LOGIN_PASSWORD).statusCode()).isEqualTo(200);
        assertThat(login("admin@sjtu.edu.cn", LOGIN_PASSWORD).statusCode()).isEqualTo(401);
    }

    @Test
    void wrongPasswordReturnsUnauthorized() throws Exception {
        createUser("admin@sjtu.edu.cn", "0000000000", Role.SUPERADMIN, UserStatus.ACTIVE, true);

        HttpResponse<String> response = login("admin@sjtu.edu.cn", "wrong");
        JsonNode body = json(response);

        assertThat(response.statusCode()).isEqualTo(401);
        assertThat(body.get("error").asText()).isEqualTo("UNAUTHORIZED");
    }

    @Test
    void unknownAccountReturnsUnauthorized() throws Exception {
        HttpResponse<String> response = login("nobody@sjtu.edu.cn", LOGIN_PASSWORD);
        JsonNode body = json(response);

        assertThat(response.statusCode()).isEqualTo(401);
        assertThat(body.get("error").asText()).isEqualTo("UNAUTHORIZED");
    }

    @Test
    void disabledUserCannotLogin() throws Exception {
        createUser("admin@sjtu.edu.cn", "0000000000", Role.SUPERADMIN, UserStatus.DISABLED, true);

        HttpResponse<String> response = login("admin@sjtu.edu.cn", LOGIN_PASSWORD);
        JsonNode body = json(response);

        assertThat(response.statusCode()).isEqualTo(403);
        assertThat(body.get("error").asText()).isEqualTo("USER_DISABLED");
    }

    @Test
    void unverifiedEmailCannotLogin() throws Exception {
        createUser("student@sjtu.edu.cn", "5190379001", Role.STUDENT, UserStatus.ACTIVE, false);

        HttpResponse<String> response = login("student@sjtu.edu.cn", LOGIN_PASSWORD);
        JsonNode body = json(response);

        assertThat(response.statusCode()).isEqualTo(403);
        assertThat(body.get("error").asText()).isEqualTo("EMAIL_NOT_VERIFIED");
    }

    @Test
    void passwordResetRequestDoesNotRevealUnknownOrIneligibleEmail() throws Exception {
        createUser("disabled@sjtu.edu.cn", null, Role.STUDENT, UserStatus.DISABLED, true);
        createUser("unverified@sjtu.edu.cn", null, Role.STUDENT, UserStatus.ACTIVE, false);

        HttpResponse<String> unknown = postJson("/api/auth/password/reset-request", null, Map.of("email", "unknown@sjtu.edu.cn"));
        HttpResponse<String> disabled = postJson("/api/auth/password/reset-request", null, Map.of("email", "disabled@sjtu.edu.cn"));
        HttpResponse<String> unverified = postJson("/api/auth/password/reset-request", null, Map.of("email", "unverified@sjtu.edu.cn"));

        assertThat(unknown.statusCode()).isEqualTo(200);
        assertThat(json(unknown).get("ok").asBoolean()).isTrue();
        assertThat(disabled.statusCode()).isEqualTo(200);
        assertThat(unverified.statusCode()).isEqualTo(200);
        assertThat(verificationCodes.findAll()).isEmpty();
    }

    @Test
    void passwordResetRequestCreatesPasswordResetCodeForVerifiedUser() throws Exception {
        createUser("student@sjtu.edu.cn", null, Role.STUDENT, UserStatus.ACTIVE, true);

        HttpResponse<String> response = postJson("/api/auth/password/reset-request", null, Map.of("email", "student@sjtu.edu.cn"));
        JsonNode body = json(response);

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(body.get("ok").asBoolean()).isTrue();
        assertThat(body.has("devVerificationCode")).isFalse();
        assertThat(lastEmailMessage().getTo()).containsExactly("student@sjtu.edu.cn");
        assertThat(verificationCodes.findFirstByEmailIgnoreCaseAndPurposeAndConsumedAtIsNullOrderByCreatedAtDesc(
            "student@sjtu.edu.cn",
            EmailVerificationCode.PURPOSE_PASSWORD_RESET
        )).isPresent();
    }

    @Test
    void passwordResetRejectsWrongCode() throws Exception {
        createUser("student@sjtu.edu.cn", null, Role.STUDENT, UserStatus.ACTIVE, true);
        verificationCodes.save(verificationCode(
            "student@sjtu.edu.cn",
            EmailVerificationCode.PURPOSE_PASSWORD_RESET,
            Instant.now().plus(Duration.ofMinutes(15)),
            null
        ));

        HttpResponse<String> response = postJson("/api/auth/password/reset", null, Map.of(
            "flowCode", RESET_FLOW_CODE,
            "email", "student@sjtu.edu.cn",
            "code", "000000",
            "password", UPDATED_REGISTER_PASSWORD,
            "confirm", UPDATED_REGISTER_PASSWORD
        ));

        assertThat(response.statusCode()).isEqualTo(400);
        assertThat(json(response).get("error").asText()).isEqualTo("INVALID_VERIFICATION_CODE");
    }

    @Test
    void passwordResetUpdatesPasswordAndRevokesExistingSessions() throws Exception {
        createUser("student@sjtu.edu.cn", null, Role.STUDENT, UserStatus.ACTIVE, true);
        String cookie = loginCookie("student@sjtu.edu.cn");
        verificationCodes.save(verificationCode(
            "student@sjtu.edu.cn",
            EmailVerificationCode.PURPOSE_PASSWORD_RESET,
            Instant.now().plus(Duration.ofMinutes(15)),
            null
        ));

        HttpResponse<String> response = postJson("/api/auth/password/reset", null, Map.of(
            "flowCode", RESET_FLOW_CODE,
            "email", "student@sjtu.edu.cn",
            "code", "123456",
            "password", UPDATED_REGISTER_PASSWORD,
            "confirm", UPDATED_REGISTER_PASSWORD
        ));

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(json(response).get("ok").asBoolean()).isTrue();
        assertThat(get("/api/account/me", cookie).statusCode()).isEqualTo(401);
        assertThat(login("student@sjtu.edu.cn", LOGIN_PASSWORD).statusCode()).isEqualTo(401);
        assertThat(login("student@sjtu.edu.cn", UPDATED_REGISTER_PASSWORD).statusCode()).isEqualTo(200);
    }

    @Test
    void loginFailuresAreRateLimited() throws Exception {
        createUser("admin@sjtu.edu.cn", "0000000000", Role.SUPERADMIN, UserStatus.ACTIVE, true);

        assertThat(login("admin@sjtu.edu.cn", "wrong-1").statusCode()).isEqualTo(401);
        assertThat(login("admin@sjtu.edu.cn", "wrong-2").statusCode()).isEqualTo(401);

        HttpResponse<String> response = login("admin@sjtu.edu.cn", LOGIN_PASSWORD);

        assertThat(response.statusCode()).isEqualTo(429);
        assertThat(json(response).get("error").asText()).isEqualTo("LOGIN_RATE_LIMITED");
    }

    @Test
    void currentUserRequiresCookie() throws Exception {
        HttpResponse<String> response = client.send(
            request("/api/account/me").GET().build(),
            HttpResponse.BodyHandlers.ofString()
        );
        JsonNode body = json(response);

        assertThat(response.statusCode()).isEqualTo(401);
        assertThat(body.get("error").asText()).isEqualTo("UNAUTHORIZED");
    }

    @Test
    void currentUserReturnsAuthenticatedUser() throws Exception {
        createUser("admin@sjtu.edu.cn", "0000000000", Role.SUPERADMIN, UserStatus.ACTIVE, true);
        String cookie = loginCookie("admin@sjtu.edu.cn");

        HttpResponse<String> response = client.send(
            request("/api/account/me").header(HttpHeaders.COOKIE, cookie).GET().build(),
            HttpResponse.BodyHandlers.ofString()
        );
        JsonNode body = json(response);

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(body.get("email").asText()).isEqualTo("admin@sjtu.edu.cn");
        assertThat(body.get("role").asText()).isEqualTo("superadmin");
        assertThat(body.get("status").asText()).isEqualTo("active");
        assertThat(body.get("permissions").toString()).contains("superadmin:access", "admin:manage");
    }

    @Test
    void accountStatsRequiresCookie() throws Exception {
        HttpResponse<String> response = get("/api/account/stats", null);

        assertThat(response.statusCode()).isEqualTo(401);
        assertThat(json(response).get("error").asText()).isEqualTo("UNAUTHORIZED");
    }

    @Test
    void accountStatsReturnsDefaults() throws Exception {
        createUser("student@sjtu.edu.cn", null, Role.STUDENT, UserStatus.ACTIVE, true);
        String cookie = loginCookie("student@sjtu.edu.cn");

        HttpResponse<String> response = get("/api/account/stats", cookie);
        JsonNode body = json(response);

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(body.get("registeredActivities").asLong()).isZero();
        assertThat(body.get("activeProjects").asLong()).isZero();
        assertThat(body.get("submittedResults").asLong()).isZero();
        assertThat(body.get("notifications").asLong()).isZero();
    }

    @Test
    void updatePasswordRequiresCookie() throws Exception {
        HttpResponse<String> response = putJson("/api/account/password", null, Map.of(
            "currentPassword", LOGIN_PASSWORD,
            "password", UPDATED_REGISTER_PASSWORD,
            "confirm", UPDATED_REGISTER_PASSWORD
        ));

        assertThat(response.statusCode()).isEqualTo(401);
        assertThat(json(response).get("error").asText()).isEqualTo("UNAUTHORIZED");
    }

    @Test
    void updatePasswordWrongCurrentPasswordIsRateLimited() throws Exception {
        createUser("student@sjtu.edu.cn", null, Role.STUDENT, UserStatus.ACTIVE, true);
        String cookie = loginCookie("student@sjtu.edu.cn");
        Map<String, String> payload = Map.of(
            "currentPassword", "wrong",
            "password", UPDATED_REGISTER_PASSWORD,
            "confirm", UPDATED_REGISTER_PASSWORD
        );

        assertThat(putJson("/api/account/password", cookie, payload).statusCode()).isEqualTo(400);
        assertThat(putJson("/api/account/password", cookie, payload).statusCode()).isEqualTo(400);
        HttpResponse<String> response = putJson("/api/account/password", cookie, Map.of(
            "currentPassword", LOGIN_PASSWORD,
            "password", UPDATED_REGISTER_PASSWORD,
            "confirm", UPDATED_REGISTER_PASSWORD
        ));

        assertThat(response.statusCode()).isEqualTo(429);
        assertThat(json(response).get("error").asText()).isEqualTo("PASSWORD_CHANGE_RATE_LIMITED");
    }

    @Test
    void updatePasswordKeepsCurrentSessionAndRevokesOtherSessions() throws Exception {
        createUser("student@sjtu.edu.cn", null, Role.STUDENT, UserStatus.ACTIVE, true);
        String currentCookie = loginCookie("student@sjtu.edu.cn");
        String otherCookie = loginCookie("student@sjtu.edu.cn");

        HttpResponse<String> response = putJson("/api/account/password", currentCookie, Map.of(
            "currentPassword", LOGIN_PASSWORD,
            "password", UPDATED_REGISTER_PASSWORD,
            "confirm", UPDATED_REGISTER_PASSWORD
        ));

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(json(response).get("ok").asBoolean()).isTrue();
        assertThat(get("/api/account/me", currentCookie).statusCode()).isEqualTo(200);
        assertThat(get("/api/account/me", otherCookie).statusCode()).isEqualTo(401);
        assertThat(login("student@sjtu.edu.cn", LOGIN_PASSWORD).statusCode()).isEqualTo(401);
        assertThat(login("student@sjtu.edu.cn", UPDATED_REGISTER_PASSWORD).statusCode()).isEqualTo(200);
    }

    @Test
    void logoutIsIdempotentAndRevokesActiveSession() throws Exception {
        createUser("admin@sjtu.edu.cn", "0000000000", Role.SUPERADMIN, UserStatus.ACTIVE, true);
        String cookie = loginCookie("admin@sjtu.edu.cn");

        assertOkLogout(null);
        assertOkLogout("social-practice-auth-token=invalid");
        assertOkLogout(cookie);
        assertOkLogout(cookie);

        HttpResponse<String> me = client.send(
            request("/api/account/me").header(HttpHeaders.COOKIE, cookie).GET().build(),
            HttpResponse.BodyHandlers.ofString()
        );
        assertThat(me.statusCode()).isEqualTo(401);
    }

    private void assertOkLogout(String cookie) throws Exception {
        HttpRequest.Builder builder = request("/api/auth/logout").POST(HttpRequest.BodyPublishers.noBody());
        if (cookie != null) builder.header(HttpHeaders.COOKIE, cookie);
        HttpResponse<String> response = client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(json(response).get("ok").asBoolean()).isTrue();
    }
}
