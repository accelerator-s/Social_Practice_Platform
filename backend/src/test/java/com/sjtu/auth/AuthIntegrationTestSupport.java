package com.sjtu.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.verify;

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
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeEach;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

// 认证域集成测试的公共环境：收紧的限流阈值、mock 发信器、HTTP 与数据准备辅助方法。
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@TestPropertySource(properties = {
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
abstract class AuthIntegrationTestSupport {
    static final String RESET_FLOW_CODE = "test-password-reset-flow-code";

    static final String REGISTER_PASSWORD = "Pass1234";
    static final String UPDATED_REGISTER_PASSWORD = "Newpass123";
    static final String LOGIN_PASSWORD = "123456";

    final HttpClient client = HttpClient.newHttpClient();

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

    // SMTP 已无开关，测试用 mock 发信器兜住发送并从正文截获验证码。
    @MockitoBean
    JavaMailSender mailSender;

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

    HttpResponse<String> register(
        String email,
        String password,
        String confirm
    ) throws Exception {
        return register(null, email, password, confirm);
    }

    HttpResponse<String> register(
        String studentId,
        String email,
        String password,
        String confirm
    ) throws Exception {
        Map<String, String> payload = new LinkedHashMap<>();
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

    HttpResponse<String> verifyEmail(String email, String code) throws Exception {
        return client.send(
            request("/api/auth/email/verify")
                .header(HttpHeaders.CONTENT_TYPE, "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json(Map.of("email", email, "code", code))))
                .build(),
            HttpResponse.BodyHandlers.ofString()
        );
    }

    HttpResponse<String> login(String account, String password) throws Exception {
        return client.send(
            request("/api/auth/login")
                .header(HttpHeaders.CONTENT_TYPE, "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json(Map.of("account", account, "password", password))))
                .build(),
            HttpResponse.BodyHandlers.ofString()
        );
    }

    String loginCookie(String account) throws Exception {
        HttpResponse<String> response = login(account, LOGIN_PASSWORD);
        assertThat(response.statusCode()).isEqualTo(200);
        String setCookie = response.headers().firstValue(HttpHeaders.SET_COOKIE).orElseThrow();
        return setCookie.split(";", 2)[0];
    }

    HttpResponse<String> get(String path, String cookie) throws Exception {
        HttpRequest.Builder builder = request(path).GET();
        if (cookie != null) builder.header(HttpHeaders.COOKIE, cookie);
        return client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    HttpResponse<String> postJson(String path, String cookie, Object payload) throws Exception {
        HttpRequest.Builder builder = request(path)
            .header(HttpHeaders.CONTENT_TYPE, "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(json(payload)));
        if (cookie != null) builder.header(HttpHeaders.COOKIE, cookie);
        return client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    HttpResponse<String> putJson(String path, String cookie, Object payload) throws Exception {
        HttpRequest.Builder builder = request(path)
            .header(HttpHeaders.CONTENT_TYPE, "application/json")
            .PUT(HttpRequest.BodyPublishers.ofString(json(payload)));
        if (cookie != null) builder.header(HttpHeaders.COOKIE, cookie);
        return client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    HttpResponse<String> delete(String path, String cookie) throws Exception {
        HttpRequest.Builder builder = request(path).DELETE();
        if (cookie != null) builder.header(HttpHeaders.COOKIE, cookie);
        return client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    HttpRequest.Builder request(String path) {
        return HttpRequest.newBuilder(URI.create("http://localhost:" + port + path));
    }

    User createUser(String email, String studentId, Role role, UserStatus status, boolean emailVerified) {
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

    EmailVerificationCode verificationCode(String email, Instant expiresAt, Instant consumedAt) {
        return verificationCode(email, EmailVerificationCode.PURPOSE_REGISTER, expiresAt, consumedAt);
    }

    EmailVerificationCode verificationCode(String email, String purpose, Instant expiresAt, Instant consumedAt) {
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

    AuthSession session(User user, String tokenHash, Instant expiresAt, Instant revokedAt) {
        AuthSession session = new AuthSession();
        session.setUser(user);
        session.setTokenHash(tokenHash);
        session.setCreatedAt(Instant.now().minus(Duration.ofHours(3)));
        session.setLastSeenAt(Instant.now().minus(Duration.ofHours(3)));
        session.setExpiresAt(expiresAt);
        session.setRevokedAt(revokedAt);
        return session;
    }

    void insertRateLimit(String key, Instant updatedAt, Instant lockedUntil) {
        jdbcTemplate.update(
            "insert into security_rate_limits (rate_key, request_count, window_started_at, locked_until, updated_at) values (?, ?, ?, ?, ?)",
            key,
            1,
            Timestamp.from(updatedAt.minus(Duration.ofMinutes(10))),
            lockedUntil == null ? null : Timestamp.from(lockedUntil),
            Timestamp.from(updatedAt)
        );
    }

    SimpleMailMessage lastEmailMessage() {
        ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender, atLeastOnce()).send(captor.capture());
        return captor.getValue();
    }

    // 验证码只存在于邮件正文（库里只有哈希），从截获的最后一封邮件里解析。
    String lastEmailCode() {
        Matcher matcher = Pattern.compile("\\d{6}").matcher(lastEmailMessage().getText());
        assertThat(matcher.find()).isTrue();
        return matcher.group();
    }

    JsonNode json(HttpResponse<String> response) throws Exception {
        return objectMapper.readTree(response.body());
    }

    String json(Object value) throws Exception {
        return objectMapper.writeValueAsString(value);
    }
}
