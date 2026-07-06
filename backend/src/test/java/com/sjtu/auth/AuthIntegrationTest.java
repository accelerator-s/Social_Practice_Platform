package com.sjtu.auth;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sjtu.auth.repository.AuthSessionRepository;
import com.sjtu.auth.repository.EmailVerificationCodeRepository;
import com.sjtu.user.domain.Role;
import com.sjtu.user.domain.User;
import com.sjtu.user.domain.UserStatus;
import com.sjtu.user.repository.UserRepository;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@TestPropertySource(properties = "app.email.verification.dev-code-response=true")
class AuthIntegrationTest {

    private final HttpClient client = HttpClient.newHttpClient();

    @Value("${local.server.port}")
    int port;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Autowired
    UserRepository users;

    @Autowired
    AuthSessionRepository sessions;

    @Autowired
    EmailVerificationCodeRepository verificationCodes;

    @Autowired
    PasswordEncoder passwordEncoder;

    @BeforeEach
    void cleanDatabase() {
        sessions.deleteAll();
        verificationCodes.deleteAll();
        users.deleteAll();
    }

    @Test
    void registerCreatesStudentWithoutStudentIdAndReturnsDevVerificationCode() throws Exception {
        HttpResponse<String> response = register("新同学", "student@sjtu.edu.cn", "123456", "123456");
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
    void registerRejectsNonSjtuEmail() throws Exception {
        HttpResponse<String> response = register("New Student", "student@example.com", "123456", "123456");
        JsonNode body = json(response);

        assertThat(response.statusCode()).isEqualTo(400);
        assertThat(body.get("error").asText()).isEqualTo("INVALID_EMAIL_DOMAIN");
    }
    @Test
    void registerRejectsSjtuSubdomainEmail() throws Exception {
        HttpResponse<String> response = register("New Student", "student@school.sjtu.edu.cn", "123456", "123456");
        JsonNode body = json(response);

        assertThat(response.statusCode()).isEqualTo(400);
        assertThat(body.get("error").asText()).isEqualTo("INVALID_EMAIL_DOMAIN");
    }
    @Test
    void registerRejectsDuplicateEmail() throws Exception {
        createUser("student@sjtu.edu.cn", "5190379001", Role.STUDENT, UserStatus.ACTIVE, false);

        HttpResponse<String> response = register("另一位同学", "student@sjtu.edu.cn", "123456", "123456");

        assertThat(response.statusCode()).isEqualTo(409);
        assertThat(json(response).get("error").asText()).isEqualTo("EMAIL_ALREADY_USED");
    }

    @Test
    void registerRejectsDuplicateStudentIdWhenProvided() throws Exception {
        createUser("student@sjtu.edu.cn", "5190379001", Role.STUDENT, UserStatus.ACTIVE, false);

        HttpResponse<String> response = register("另一位同学", "5190379001", "other@sjtu.edu.cn", "123456", "123456");

        assertThat(response.statusCode()).isEqualTo(409);
        assertThat(json(response).get("error").asText()).isEqualTo("STUDENT_ID_ALREADY_USED");
    }

    @Test
    void registerRejectsPasswordMismatch() throws Exception {
        HttpResponse<String> response = register("新同学", "student@sjtu.edu.cn", "123456", "654321");
        JsonNode body = json(response);

        assertThat(response.statusCode()).isEqualTo(400);
        assertThat(body.get("error").asText()).isEqualTo("PASSWORD_MISMATCH");
    }

    @Test
    void verifyEmailMarksUserVerified() throws Exception {
        HttpResponse<String> register = register("新同学", "student@sjtu.edu.cn", "123456", "123456");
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
        register("新同学", "student@sjtu.edu.cn", "123456", "123456");

        HttpResponse<String> response = verifyEmail("student@sjtu.edu.cn", "000000");
        JsonNode body = json(response);

        assertThat(response.statusCode()).isEqualTo(400);
        assertThat(body.get("error").asText()).isEqualTo("INVALID_VERIFICATION_CODE");
    }

    @Test
    void loginWithEmailCreatesSessionCookie() throws Exception {
        createUser("admin@sjtu.edu.cn", "0000000000", Role.SUPERADMIN, UserStatus.ACTIVE, true);

        HttpResponse<String> response = login("admin@sjtu.edu.cn", "123456");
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

        HttpResponse<String> response = login("5190379001", "123456");
        JsonNode body = json(response);

        assertThat(response.statusCode()).isEqualTo(401);
        assertThat(body.get("error").asText()).isEqualTo("UNAUTHORIZED");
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
        HttpResponse<String> response = login("nobody@sjtu.edu.cn", "123456");
        JsonNode body = json(response);

        assertThat(response.statusCode()).isEqualTo(401);
        assertThat(body.get("error").asText()).isEqualTo("UNAUTHORIZED");
    }

    @Test
    void disabledUserCannotLogin() throws Exception {
        createUser("admin@sjtu.edu.cn", "0000000000", Role.SUPERADMIN, UserStatus.DISABLED, true);

        HttpResponse<String> response = login("admin@sjtu.edu.cn", "123456");
        JsonNode body = json(response);

        assertThat(response.statusCode()).isEqualTo(403);
        assertThat(body.get("error").asText()).isEqualTo("USER_DISABLED");
    }

    @Test
    void unverifiedEmailDoesNotBlockLogin() throws Exception {
        createUser("student@sjtu.edu.cn", "5190379001", Role.STUDENT, UserStatus.ACTIVE, false);

        HttpResponse<String> response = login("student@sjtu.edu.cn", "123456");
        JsonNode body = json(response);

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(body.at("/user/emailVerified").asBoolean()).isFalse();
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
        HttpResponse<String> response = login(account, "123456");
        assertThat(response.statusCode()).isEqualTo(200);
        String setCookie = response.headers().firstValue(HttpHeaders.SET_COOKIE).orElseThrow();
        return setCookie.split(";", 2)[0];
    }

    private HttpRequest.Builder request(String path) {
        return HttpRequest.newBuilder(URI.create("http://localhost:" + port + path));
    }

    private User createUser(String email, String studentId, Role role, UserStatus status, boolean emailVerified) {
        User user = new User();
        user.setName("测试用户");
        user.setEmail(email);
        user.setStudentId(studentId);
        user.setPasswordHash(passwordEncoder.encode("123456"));
        user.setRole(role);
        user.setStatus(status);
        user.setEmailVerified(emailVerified);
        return users.save(user);
    }

    private JsonNode json(HttpResponse<String> response) throws Exception {
        return objectMapper.readTree(response.body());
    }

    private String json(Object value) throws Exception {
        return objectMapper.writeValueAsString(value);
    }
}