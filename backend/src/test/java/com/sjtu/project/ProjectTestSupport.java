package com.sjtu.project;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sjtu.activity.repository.ActivityRepository;
import com.sjtu.activity.repository.RegistrationRepository;
import com.sjtu.auth.repository.AuthSessionRepository;
import com.sjtu.outcome.repository.OutcomeRepository;
import com.sjtu.project.repository.ProjectMembershipRepository;
import com.sjtu.project.repository.ProjectRepository;
import com.sjtu.user.domain.Role;
import com.sjtu.user.domain.User;
import com.sjtu.user.domain.UserStatus;
import com.sjtu.user.repository.UserRepository;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

// 项目域集成测试的公共部分：库表清理、建号登录、项目申报样例与 HTTP 工具。
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
abstract class ProjectTestSupport {

    static final String PASSWORD = "123456";

    // 不用 @TempDir：子类共享同一个 Spring 上下文，上传目录必须跨类稳定。
    static final Path uploadDir = createUploadDir();

    private static Path createUploadDir() {
        try {
            return Files.createTempDirectory("project-test-uploads");
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @DynamicPropertySource
    static void uploadProperties(DynamicPropertyRegistry registry) {
        registry.add("app.upload.dir", () -> uploadDir.toString());
    }

    final HttpClient client = HttpClient.newHttpClient();
    final ObjectMapper objectMapper = new ObjectMapper();

    @Value("${local.server.port}")
    int port;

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
    PasswordEncoder passwordEncoder;

    @Autowired
    org.springframework.jdbc.core.JdbcTemplate jdbc;

    @BeforeEach
    void cleanDatabase() {
        jdbc.update("delete from review_history");
        registrations.deleteAll();
        activities.deleteAll();
        outcomes.deleteAll();
        memberships.deleteAll();
        projects.deleteAll();
        sessions.deleteAll();
        users.deleteAll();
    }

    Map<String, Object> projectPayload() {
        return Map.of(
            "name", "满满项目",
            "summary", "走进革命圣地开展红色教育实践。",
            "locations", List.of(Map.of(
                "province", "陕西省",
                "centroid", List.of(109.49, 36.59)
            )),
            "category", 0,
            "content", "## 宝塔山\n\n走进革命旧址，聆听讲解。\n\n![宝塔山合影](/img/tower.svg)",
            "outcomesPlan", List.of("实践报告一份"),
            "schedule", List.of(Map.of(
                "phase", "前期调研",
                "date", "2026-08-01",
                "endDate", "2026-08-01",
                "locations", List.of(0)
            ))
        );
    }

    void approveProject(String student, String admin, long id) throws Exception {
        HttpResponse<String> decision = post(
            "/api/admin/projects/reviews/" + id + "/decision",
            admin,
            Map.of("decision", "approved")
        );
        assertThat(decision.statusCode()).isEqualTo(200);
    }

    long createProject(String cookie, Map<String, Object> payload) throws Exception {
        HttpResponse<String> response = post("/api/workspace/projects/submit", cookie, payload);
        assertThat(response.statusCode()).isEqualTo(200);
        return json(response).get("id").asLong();
    }

    void createUser(String email, String name, Role role) {
        User user = new User();
        user.setName(name);
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(PASSWORD));
        user.setRole(role);
        user.setStatus(UserStatus.ACTIVE);
        user.setEmailVerified(true);
        users.save(user);
    }

    String loginCookie(String email) throws Exception {
        HttpResponse<String> response = post("/api/auth/login", null, Map.of("account", email, "password", PASSWORD));
        assertThat(response.statusCode()).isEqualTo(200);
        String setCookie = response.headers().firstValue(HttpHeaders.SET_COOKIE).orElseThrow();
        return setCookie.split(";", 2)[0];
    }

    HttpResponse<String> get(String path, String cookie) throws Exception {
        HttpRequest.Builder builder = request(path).GET();
        if (cookie != null) builder.header(HttpHeaders.COOKIE, cookie);
        return client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    HttpResponse<String> post(String path, String cookie, Object payload) throws Exception {
        HttpRequest.Builder builder = request(path).header(HttpHeaders.CONTENT_TYPE, "application/json");
        builder = payload == null
            ? builder.POST(HttpRequest.BodyPublishers.noBody())
            : builder.POST(HttpRequest.BodyPublishers.ofString(writeJson(payload)));
        if (cookie != null) builder.header(HttpHeaders.COOKIE, cookie);
        return client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    HttpResponse<String> put(String path, String cookie, Object payload) throws Exception {
        HttpRequest.Builder builder = request(path)
            .header(HttpHeaders.CONTENT_TYPE, "application/json")
            .PUT(HttpRequest.BodyPublishers.ofString(writeJson(payload)));
        if (cookie != null) builder.header(HttpHeaders.COOKIE, cookie);
        return client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    HttpRequest.Builder request(String path) {
        return HttpRequest.newBuilder(URI.create("http://localhost:" + port + path));
    }

    JsonNode json(HttpResponse<String> response) throws Exception {
        return objectMapper.readTree(response.body());
    }

    String writeJson(Object payload) throws Exception {
        return objectMapper.writeValueAsString(payload);
    }
}
