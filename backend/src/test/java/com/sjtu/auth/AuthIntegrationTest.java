package com.sjtu.auth;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sjtu.activity.repository.ActivityRepository;
import com.sjtu.activity.repository.RegistrationRepository;
import com.sjtu.auth.domain.AuthSession;
import com.sjtu.auth.domain.EmailVerificationCode;
import com.sjtu.auth.repository.AuthSessionRepository;
import com.sjtu.auth.repository.EmailVerificationCodeRepository;
import com.sjtu.outcome.repository.OutcomeRepository;
import com.sjtu.project.repository.ProjectMembershipRepository;
import com.sjtu.project.repository.ProjectRepository;
import com.sjtu.support.security.AuthCleanupResult;
import com.sjtu.support.security.AuthCleanupService;
import com.sjtu.support.security.SecurityRateLimitRepository;
import com.sjtu.user.domain.Role;
import com.sjtu.user.domain.User;
import com.sjtu.user.domain.UserStatus;
import com.sjtu.user.repository.UserRepository;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@TestPropertySource(properties = {
    "app.email.verification.dev-code-response=true",
    "app.email.smtp.enabled=false",
    "app.security.rate-limit.register.ip.max-attempts=2",
    "app.security.rate-limit.register.email.max-attempts=2",
    "app.security.rate-limit.email-verification.send-ip.max-attempts=20",
    "app.security.rate-limit.email-verification.send-email.max-attempts=20",
    "app.security.rate-limit.email-verification.verify-ip.max-attempts=20",
    "app.security.rate-limit.email-verification.verify-email.max-attempts=2",
    "app.security.login-protection.ip.max-attempts=20",
    "app.security.login-protection.email.max-attempts=2",
    "app.auth.cleanup.verification-code-retention=PT1H",
    "app.auth.cleanup.rate-limit-retention=PT1H",
    "app.auth.cleanup.expired-session-retention=PT1H",
    "app.auth.cleanup.revoked-session-retention=PT1H"
})
class AuthIntegrationTest {
    private static final String RESET_FLOW_CODE = "test-password-reset-flow-code";

    private static final String REGISTER_PASSWORD = "Pass1234";
    private static final String UPDATED_REGISTER_PASSWORD = "Newpass123";
    private static final String LOGIN_PASSWORD = "123456";

    private final HttpClient client = HttpClient.newHttpClient();

    @Value("${local.server.port}")
    int port;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Autowired
    RegistrationRepository registrations;

    @Autowired
    ActivityRepository activities;

    @Autowired
    OutcomeRepository outcomes;

    @Autowired
    ProjectRepository projects;

    @Autowired
    ProjectMembershipRepository memberships;

    @Autowired
    UserRepository users;

    @Autowired
    AuthSessionRepository sessions;

    @Autowired
    EmailVerificationCodeRepository verificationCodes;

    @Autowired
    SecurityRateLimitRepository rateLimits;

    @Autowired
    AuthCleanupService cleanupService;

    @Autowired
    JdbcTemplate jdbcTemplate;

    @Autowired
    PasswordEncoder passwordEncoder;

    @BeforeEach
    void cleanDatabase() {
        rateLimits.deleteAll();
        sessions.deleteAll();
        verificationCodes.deleteAll();
        registrations.deleteAll();
        activities.deleteAll();
        outcomes.deleteAll();
        memberships.deleteAll();
        projects.deleteAll();
        users.deleteAll();
    }

    @Test
    void registerCreatesStudentWithoutStudentIdAndReturnsDevVerificationCode() throws Exception {
        HttpResponse<String> response = register("New Student", "student@sjtu.edu.cn", REGISTER_PASSWORD, REGISTER_PASSWORD);
        JsonNode body = json(response);

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(body.get("ok").asBoolean()).isTrue();
        assertThat(body.get("email").asText()).isEqualTo("student@sjtu.edu.cn");
        assertThat(body.get("emailVerified").asBoolean()).isFalse();
        assertThat(body.get("devVerificationCode").asText()).matches("\\d{6}");

        User user = users.findByEmailIgnoreCase("student@sjtu.edu.cn").orElseThrow();
        assertThat(user.getRole()).isEqualTo(Role.STUDENT);
        assertThat(user.getStatus()).isEqualTo(UserStatus.ACTIVE);
        assertThat(user.isEmailVerified()).isFalse();
        assertThat(user.getStudentId()).isNull();
    }

    @Test
    void registerAgainForUnverifiedEmailOnlyResendsCode() throws Exception {
        HttpResponse<String> firstRegister = register("Old Name", "student@sjtu.edu.cn", REGISTER_PASSWORD, REGISTER_PASSWORD);
        String oldCode = json(firstRegister).get("devVerificationCode").asText();

        HttpResponse<String> secondRegister = register("New Name", "student@sjtu.edu.cn", UPDATED_REGISTER_PASSWORD, UPDATED_REGISTER_PASSWORD);
        String newCode = json(secondRegister).get("devVerificationCode").asText();

        assertThat(secondRegister.statusCode()).isEqualTo(200);
        assertThat(users.count()).isEqualTo(1);
        User user = users.findByEmailIgnoreCase("student@sjtu.edu.cn").orElseThrow();
        assertThat(user.getName()).isEqualTo("Old Name");
        assertThat(passwordEncoder.matches(REGISTER_PASSWORD, user.getPasswordHash())).isTrue();
        assertThat(passwordEncoder.matches(UPDATED_REGISTER_PASSWORD, user.getPasswordHash())).isFalse();
        assertThat(verifyEmail("student@sjtu.edu.cn", oldCode).statusCode()).isEqualTo(400);
        assertThat(verifyEmail("student@sjtu.edu.cn", newCode).statusCode()).isEqualTo(200);
        assertThat(login("student@sjtu.edu.cn", REGISTER_PASSWORD).statusCode()).isEqualTo(200);
    }

    @Test
    void registerRejectsWeakPassword() throws Exception {
        HttpResponse<String> response = register("New Student", "student@sjtu.edu.cn", "password", "password");
        JsonNode body = json(response);

        assertThat(response.statusCode()).isEqualTo(400);
        assertThat(body.get("error").asText()).isEqualTo("PASSWORD_WEAK");
    }

    @Test
    void registerRejectsNonSjtuEmail() throws Exception {
        HttpResponse<String> response = register("New Student", "student@example.com", REGISTER_PASSWORD, REGISTER_PASSWORD);
        JsonNode body = json(response);

        assertThat(response.statusCode()).isEqualTo(400);
        assertThat(body.get("error").asText()).isEqualTo("INVALID_EMAIL_DOMAIN");
    }

    @Test
    void registerRejectsSjtuSubdomainEmail() throws Exception {
        HttpResponse<String> response = register("New Student", "student@school.sjtu.edu.cn", REGISTER_PASSWORD, REGISTER_PASSWORD);
        JsonNode body = json(response);

        assertThat(response.statusCode()).isEqualTo(400);
        assertThat(body.get("error").asText()).isEqualTo("INVALID_EMAIL_DOMAIN");
    }

    @Test
    void registerRejectsDuplicateVerifiedEmail() throws Exception {
        createUser("student@sjtu.edu.cn", "5190379001", Role.STUDENT, UserStatus.ACTIVE, true);

        HttpResponse<String> response = register("Another Student", "student@sjtu.edu.cn", REGISTER_PASSWORD, REGISTER_PASSWORD);

        assertThat(response.statusCode()).isEqualTo(409);
        assertThat(json(response).get("error").asText()).isEqualTo("EMAIL_ALREADY_USED");
    }

    @Test
    void registerRejectsDuplicateStudentIdWhenProvided() throws Exception {
        createUser("student@sjtu.edu.cn", "5190379001", Role.STUDENT, UserStatus.ACTIVE, false);

        HttpResponse<String> response = register("Another Student", "5190379001", "other@sjtu.edu.cn", REGISTER_PASSWORD, REGISTER_PASSWORD);

        assertThat(response.statusCode()).isEqualTo(409);
        assertThat(json(response).get("error").asText()).isEqualTo("STUDENT_ID_ALREADY_USED");
    }

    @Test
    void registerRejectsPasswordMismatch() throws Exception {
        HttpResponse<String> response = register("New Student", "student@sjtu.edu.cn", REGISTER_PASSWORD, "Pass4321");
        JsonNode body = json(response);

        assertThat(response.statusCode()).isEqualTo(400);
        assertThat(body.get("error").asText()).isEqualTo("PASSWORD_MISMATCH");
    }

    @Test
    void registerRequestsAreRateLimited() throws Exception {
        assertThat(register("One", "one@sjtu.edu.cn", REGISTER_PASSWORD, REGISTER_PASSWORD).statusCode()).isEqualTo(200);
        assertThat(register("Two", "two@sjtu.edu.cn", REGISTER_PASSWORD, REGISTER_PASSWORD).statusCode()).isEqualTo(200);

        HttpResponse<String> response = register("Three", "three@sjtu.edu.cn", REGISTER_PASSWORD, REGISTER_PASSWORD);

        assertThat(response.statusCode()).isEqualTo(429);
        assertThat(json(response).get("error").asText()).isEqualTo("REGISTER_RATE_LIMITED");
    }

    @Test
    void verifyEmailMarksUserVerified() throws Exception {
        HttpResponse<String> register = register("New Student", "student@sjtu.edu.cn", REGISTER_PASSWORD, REGISTER_PASSWORD);
        String code = json(register).get("devVerificationCode").asText();

        HttpResponse<String> response = verifyEmail("student@sjtu.edu.cn", code);
        JsonNode body = json(response);

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(body.get("ok").asBoolean()).isTrue();
        assertThat(body.get("emailVerified").asBoolean()).isTrue();
        assertThat(users.findByEmailIgnoreCase("student@sjtu.edu.cn").orElseThrow().isEmailVerified()).isTrue();
    }

    @Test
    void verifyEmailRejectsWrongCode() throws Exception {
        register("New Student", "student@sjtu.edu.cn", REGISTER_PASSWORD, REGISTER_PASSWORD);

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
        HttpResponse<String> register = register("New Student", "student@sjtu.edu.cn", REGISTER_PASSWORD, REGISTER_PASSWORD);
        String code = json(register).get("devVerificationCode").asText();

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
    void adminPathRequiresLogin() throws Exception {
        HttpResponse<String> response = get("/api/admin/anything", null);

        assertThat(response.statusCode()).isEqualTo(401);
        assertThat(json(response).get("error").asText()).isEqualTo("UNAUTHORIZED");
    }

    @Test
    void unmatchedApiPathRequiresLogin() throws Exception {
        HttpResponse<String> response = get("/api/workspace/projects", null);

        assertThat(response.statusCode()).isEqualTo(401);
        assertThat(json(response).get("error").asText()).isEqualTo("UNAUTHORIZED");
    }

    @Test
    void contentApiRequiresLoginOutsidePublicMap() throws Exception {
        HttpResponse<String> response = get("/api/locations", null);

        assertThat(response.statusCode()).isEqualTo(401);
        assertThat(json(response).get("error").asText()).isEqualTo("UNAUTHORIZED");
    }

    @Test
    void publicMapApiDoesNotRequireLogin() throws Exception {
        HttpResponse<String> response = get("/api/public/map/locations", null);

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(json(response)).isEmpty();
    }

    @Test
    void studentCannotAccessAdminPath() throws Exception {
        createUser("student@sjtu.edu.cn", null, Role.STUDENT, UserStatus.ACTIVE, true);
        String cookie = loginCookie("student@sjtu.edu.cn");

        HttpResponse<String> response = get("/api/admin/anything", cookie);

        assertThat(response.statusCode()).isEqualTo(403);
        assertThat(json(response).get("error").asText()).isEqualTo("FORBIDDEN");
    }

    @Test
    void adminCannotAccessSuperadminAdminManagement() throws Exception {
        createUser("admin@sjtu.edu.cn", null, Role.ADMIN, UserStatus.ACTIVE, true);
        String cookie = loginCookie("admin@sjtu.edu.cn");

        HttpResponse<String> response = get("/api/superadmin/admins", cookie);

        assertThat(response.statusCode()).isEqualTo(403);
        assertThat(json(response).get("error").asText()).isEqualTo("FORBIDDEN");
    }

    @Test
    void superadminCanListAdmins() throws Exception {
        createUser("root@sjtu.edu.cn", null, Role.SUPERADMIN, UserStatus.ACTIVE, true);
        createUser("admin@sjtu.edu.cn", null, Role.ADMIN, UserStatus.ACTIVE, true);
        createUser("student@sjtu.edu.cn", null, Role.STUDENT, UserStatus.ACTIVE, true);
        String cookie = loginCookie("root@sjtu.edu.cn");

        HttpResponse<String> response = get("/api/superadmin/admins", cookie);
        JsonNode body = json(response);

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(body).hasSize(1);
        assertThat(body.get(0).get("email").asText()).isEqualTo("admin@sjtu.edu.cn");
        assertThat(body.get(0).get("role").asText()).isEqualTo("admin");
    }

    @Test
    void superadminCanPromoteVerifiedActiveUserToAdmin() throws Exception {
        createUser("root@sjtu.edu.cn", null, Role.SUPERADMIN, UserStatus.ACTIVE, true);
        User student = createUser("student@sjtu.edu.cn", null, Role.STUDENT, UserStatus.ACTIVE, true);
        String cookie = loginCookie("root@sjtu.edu.cn");

        HttpResponse<String> response = postJson("/api/superadmin/admins", cookie, Map.of("userId", student.getId()));
        JsonNode body = json(response);

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(body.get("role").asText()).isEqualTo("admin");
        assertThat(body.get("permissions").toString()).contains("admin:access");
        assertThat(users.findById(student.getId()).orElseThrow().getRole()).isEqualTo(Role.ADMIN);
    }

    @Test
    void superadminCannotPromoteUnverifiedUser() throws Exception {
        createUser("root@sjtu.edu.cn", null, Role.SUPERADMIN, UserStatus.ACTIVE, true);
        User student = createUser("student@sjtu.edu.cn", null, Role.STUDENT, UserStatus.ACTIVE, false);
        String cookie = loginCookie("root@sjtu.edu.cn");

        HttpResponse<String> response = postJson("/api/superadmin/admins", cookie, Map.of("userId", student.getId()));

        assertThat(response.statusCode()).isEqualTo(400);
        assertThat(json(response).get("error").asText()).isEqualTo("EMAIL_NOT_VERIFIED");
        assertThat(users.findById(student.getId()).orElseThrow().getRole()).isEqualTo(Role.STUDENT);
    }

    @Test
    void superadminCannotPromoteDisabledUser() throws Exception {
        createUser("root@sjtu.edu.cn", null, Role.SUPERADMIN, UserStatus.ACTIVE, true);
        User student = createUser("disabled@sjtu.edu.cn", null, Role.STUDENT, UserStatus.DISABLED, true);
        String cookie = loginCookie("root@sjtu.edu.cn");

        HttpResponse<String> response = postJson(
            "/api/superadmin/admins",
            cookie,
            Map.of("userId", student.getId())
        );

        assertThat(response.statusCode()).isEqualTo(400);
        assertThat(json(response).get("error").asText()).isEqualTo("USER_NOT_ACTIVE");
        assertThat(users.findById(student.getId()).orElseThrow().getRole()).isEqualTo(Role.STUDENT);
    }

    @Test
    void superadminCanRevokeAdminToStudent() throws Exception {
        createUser("root@sjtu.edu.cn", null, Role.SUPERADMIN, UserStatus.ACTIVE, true);
        User admin = createUser("admin@sjtu.edu.cn", null, Role.ADMIN, UserStatus.ACTIVE, true);
        String cookie = loginCookie("root@sjtu.edu.cn");

        HttpResponse<String> response = delete("/api/superadmin/admins/" + admin.getId(), cookie);
        JsonNode body = json(response);

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(body.get("role").asText()).isEqualTo("student");
        assertThat(users.findById(admin.getId()).orElseThrow().getRole()).isEqualTo(Role.STUDENT);
    }

    @Test
    void superadminCannotRevokeSuperadmin() throws Exception {
        User root = createUser("root@sjtu.edu.cn", null, Role.SUPERADMIN, UserStatus.ACTIVE, true);
        String cookie = loginCookie("root@sjtu.edu.cn");

        HttpResponse<String> response = delete("/api/superadmin/admins/" + root.getId(), cookie);

        assertThat(response.statusCode()).isEqualTo(403);
        assertThat(json(response).get("error").asText()).isEqualTo("CANNOT_REVOKE_SUPERADMIN");
    }

    @Test
    void superadminCanSearchDisableAndEnableUsers() throws Exception {
        createUser("root@sjtu.edu.cn", null, Role.SUPERADMIN, UserStatus.ACTIVE, true);
        User student = createUser("managed@sjtu.edu.cn", "520001", Role.STUDENT, UserStatus.ACTIVE, true);
        String rootCookie = loginCookie("root@sjtu.edu.cn");
        String studentCookie = loginCookie(student.getEmail());

        HttpResponse<String> list = get("/api/superadmin/users?query=managed&role=student", rootCookie);
        assertThat(list.statusCode()).isEqualTo(200);
        assertThat(json(list).get("items")).hasSize(1);
        assertThat(json(list).get("items").get(0).get("email").asText()).isEqualTo(student.getEmail());

        HttpResponse<String> disabled = putJson(
            "/api/superadmin/users/" + student.getId() + "/status",
            rootCookie,
            Map.of("status", "disabled", "reason", "Repeated policy violations")
        );
        assertThat(disabled.statusCode()).isEqualTo(200);
        assertThat(json(disabled).get("status").asText()).isEqualTo("disabled");
        assertThat(get("/api/account/me", studentCookie).statusCode()).isEqualTo(401);

        HttpResponse<String> enabled = putJson(
            "/api/superadmin/users/" + student.getId() + "/status",
            rootCookie,
            Map.of("status", "active")
        );
        assertThat(enabled.statusCode()).isEqualTo(200);
        assertThat(get("/api/account/me", studentCookie).statusCode()).isEqualTo(401);
        assertThat(login(student.getEmail(), LOGIN_PASSWORD).statusCode()).isEqualTo(200);
    }

    @Test
    void accountNotificationsAreRecipientScopedAndReadIsIdempotent() throws Exception {
        createUser("root@sjtu.edu.cn", null, Role.SUPERADMIN, UserStatus.ACTIVE, true);
        User student = createUser("notify@sjtu.edu.cn", null, Role.STUDENT, UserStatus.ACTIVE, true);
        User other = createUser("other-notify@sjtu.edu.cn", null, Role.STUDENT, UserStatus.ACTIVE, true);
        String rootCookie = loginCookie("root@sjtu.edu.cn");

        assertThat(postJson(
            "/api/superadmin/admins",
            rootCookie,
            Map.of("userId", student.getId())
        ).statusCode()).isEqualTo(200);

        String studentCookie = loginCookie(student.getEmail());
        String otherCookie = loginCookie(other.getEmail());
        JsonNode page = json(get("/api/account/notifications", studentCookie));
        assertThat(page.get("items")).hasSize(1);
        JsonNode notification = page.get("items").get(0);
        assertThat(notification.get("templateKey").asText()).isEqualTo("account.promotedAdmin");
        long notificationId = notification.get("id").asLong();

        assertThat(json(get("/api/account/notifications/unread-count", studentCookie)).get("count").asLong())
            .isEqualTo(1);
        assertThat(putJson(
            "/api/account/notifications/" + notificationId + "/read",
            otherCookie,
            Map.of()
        ).statusCode()).isEqualTo(404);
        assertThat(putJson(
            "/api/account/notifications/" + notificationId + "/read",
            studentCookie,
            Map.of()
        ).statusCode()).isEqualTo(200);
        assertThat(putJson(
            "/api/account/notifications/" + notificationId + "/read",
            studentCookie,
            Map.of()
        ).statusCode()).isEqualTo(200);
        assertThat(json(get("/api/account/notifications/unread-count", studentCookie)).get("count").asLong())
            .isZero();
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

    private HttpResponse<String> register(
        String name,
        String email,
        String password,
        String confirm
    ) throws Exception {
        return register(name, null, email, password, confirm);
    }

    private HttpResponse<String> register(
        String name,
        String studentId,
        String email,
        String password,
        String confirm
    ) throws Exception {
        Map<String, String> payload = new LinkedHashMap<>();
        payload.put("name", name);
        if (studentId != null) payload.put("studentId", studentId);
        payload.put("email", email);
        payload.put("password", password);
        payload.put("confirm", confirm);

        return client.send(
            request("/api/auth/register")
                .header(HttpHeaders.CONTENT_TYPE, "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json(payload)))
                .build(),
            HttpResponse.BodyHandlers.ofString()
        );
    }

    private HttpResponse<String> verifyEmail(String email, String code) throws Exception {
        return client.send(
            request("/api/auth/email/verify")
                .header(HttpHeaders.CONTENT_TYPE, "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json(Map.of("email", email, "code", code))))
                .build(),
            HttpResponse.BodyHandlers.ofString()
        );
    }

    private HttpResponse<String> login(String account, String password) throws Exception {
        return client.send(
            request("/api/auth/login")
                .header(HttpHeaders.CONTENT_TYPE, "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json(Map.of("account", account, "password", password))))
                .build(),
            HttpResponse.BodyHandlers.ofString()
        );
    }

    private String loginCookie(String account) throws Exception {
        HttpResponse<String> response = login(account, LOGIN_PASSWORD);
        assertThat(response.statusCode()).isEqualTo(200);
        String setCookie = response.headers().firstValue(HttpHeaders.SET_COOKIE).orElseThrow();
        return setCookie.split(";", 2)[0];
    }

    private HttpResponse<String> get(String path, String cookie) throws Exception {
        HttpRequest.Builder builder = request(path).GET();
        if (cookie != null) builder.header(HttpHeaders.COOKIE, cookie);
        return client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> postJson(String path, String cookie, Object payload) throws Exception {
        HttpRequest.Builder builder = request(path)
            .header(HttpHeaders.CONTENT_TYPE, "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(json(payload)));
        if (cookie != null) builder.header(HttpHeaders.COOKIE, cookie);
        return client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> putJson(String path, String cookie, Object payload) throws Exception {
        HttpRequest.Builder builder = request(path)
            .header(HttpHeaders.CONTENT_TYPE, "application/json")
            .PUT(HttpRequest.BodyPublishers.ofString(json(payload)));
        if (cookie != null) builder.header(HttpHeaders.COOKIE, cookie);
        return client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> delete(String path, String cookie) throws Exception {
        HttpRequest.Builder builder = request(path).DELETE();
        if (cookie != null) builder.header(HttpHeaders.COOKIE, cookie);
        return client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpRequest.Builder request(String path) {
        return HttpRequest.newBuilder(URI.create("http://localhost:" + port + path));
    }

    private User createUser(String email, String studentId, Role role, UserStatus status, boolean emailVerified) {
        User user = new User();
        user.setName("Test User");
        user.setEmail(email);
        user.setStudentId(studentId);
        user.setPasswordHash(passwordEncoder.encode(LOGIN_PASSWORD));
        user.setRole(role);
        user.setStatus(status);
        user.setEmailVerified(emailVerified);
        return users.save(user);
    }

    private EmailVerificationCode verificationCode(String email, Instant expiresAt, Instant consumedAt) {
        return verificationCode(email, EmailVerificationCode.PURPOSE_REGISTER, expiresAt, consumedAt);
    }

    private EmailVerificationCode verificationCode(String email, String purpose, Instant expiresAt, Instant consumedAt) {
        EmailVerificationCode code = new EmailVerificationCode();
        code.setEmail(email);
        code.setPurpose(purpose);
        code.setCodeHash(passwordEncoder.encode("123456"));
        if (EmailVerificationCode.PURPOSE_PASSWORD_RESET.equals(purpose)) {
            code.setFlowTokenHash(passwordEncoder.encode(RESET_FLOW_CODE));
        }
        code.setCreatedAt(Instant.now().minus(Duration.ofHours(3)));
        code.setExpiresAt(expiresAt);
        code.setConsumedAt(consumedAt);
        return code;
    }

    private AuthSession session(User user, String tokenHash, Instant expiresAt, Instant revokedAt) {
        AuthSession session = new AuthSession();
        session.setUser(user);
        session.setTokenHash(tokenHash);
        session.setCreatedAt(Instant.now().minus(Duration.ofHours(3)));
        session.setLastSeenAt(Instant.now().minus(Duration.ofHours(3)));
        session.setExpiresAt(expiresAt);
        session.setRevokedAt(revokedAt);
        return session;
    }

    private void insertRateLimit(String key, Instant updatedAt, Instant lockedUntil) {
        jdbcTemplate.update(
            "insert into security_rate_limits (rate_key, request_count, window_started_at, locked_until, updated_at) values (?, ?, ?, ?, ?)",
            key,
            1,
            Timestamp.from(updatedAt.minus(Duration.ofMinutes(10))),
            lockedUntil == null ? null : Timestamp.from(lockedUntil),
            Timestamp.from(updatedAt)
        );
    }

    private JsonNode json(HttpResponse<String> response) throws Exception {
        return objectMapper.readTree(response.body());
    }

    private String json(Object value) throws Exception {
        return objectMapper.writeValueAsString(value);
    }
}
