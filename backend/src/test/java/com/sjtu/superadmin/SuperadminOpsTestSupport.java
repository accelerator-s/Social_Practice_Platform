package com.sjtu.superadmin;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sjtu.activity.repository.ActivityRepository;
import com.sjtu.activity.repository.RegistrationRepository;
import com.sjtu.auth.repository.AuthSessionRepository;
import com.sjtu.outcome.repository.OutcomeRepository;
import com.sjtu.project.repository.ProjectMembershipRepository;
import com.sjtu.project.repository.ProjectRepository;
import com.sjtu.superadmin.repository.AuditLogRepository;
import com.sjtu.superadmin.repository.GovernanceFlagRepository;
import com.sjtu.superadmin.repository.OpsAlertRepository;
import com.sjtu.superadmin.repository.RequestMetricBucketRepository;
import com.sjtu.superadmin.repository.VisitStatRepository;
import com.sjtu.support.MultipartTestBody;
import com.sjtu.support.metrics.RequestMetricsCollector;
import com.sjtu.support.security.SecurityRateLimitRepository;
import com.sjtu.user.domain.Role;
import com.sjtu.user.domain.User;
import com.sjtu.user.domain.UserStatus;
import com.sjtu.user.repository.UserRepository;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

// 运维台测试的公共部分：库表清理、建号登录与 HTTP 工具。
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
abstract class SuperadminOpsTestSupport {

    static final String PASSWORD = "123456";

    @TempDir
    static Path privateUploadDir;

    @DynamicPropertySource
    static void uploadProperties(DynamicPropertyRegistry registry) {
        registry.add("app.upload.private-dir", () -> privateUploadDir.toString());
    }

    final HttpClient client = HttpClient.newHttpClient();
    final ObjectMapper objectMapper = new ObjectMapper();

    @Value("${local.server.port}")
    int port;

    @Autowired
    UserRepository users;

    @Autowired
    AuthSessionRepository sessions;

    @Autowired
    RegistrationRepository registrations;

    @Autowired
    ActivityRepository activities;

    @Autowired
    OutcomeRepository outcomes;

    @Autowired
    ProjectMembershipRepository memberships;

    @Autowired
    ProjectRepository projects;

    @Autowired
    AuditLogRepository auditLogs;

    @Autowired
    OpsAlertRepository opsAlerts;

    @Autowired
    GovernanceFlagRepository governanceFlags;

    @Autowired
    RequestMetricBucketRepository metricBuckets;

    @Autowired
    VisitStatRepository visitStats;

    @Autowired
    SecurityRateLimitRepository rateLimits;

    @Autowired
    RequestMetricsCollector collector;

    @Autowired
    PasswordEncoder passwordEncoder;

    @BeforeEach
    void cleanDatabase() {
        // 先把其他用例在内存里攒下的指标排空，避免串进本次断言。
        collector.flushAll();
        metricBuckets.deleteAll();
        visitStats.deleteAll();
        auditLogs.deleteAll();
        opsAlerts.deleteAll();
        governanceFlags.deleteAll();
        rateLimits.deleteAll();
        registrations.deleteAll();
        activities.deleteAll();
        outcomes.deleteAll();
        memberships.deleteAll();
        projects.deleteAll();
        sessions.deleteAll();
        users.deleteAll();
    }

    User createUser(String email, String name, Role role) {
        User user = new User();
        user.setName(name);
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(PASSWORD));
        user.setRole(role);
        user.setStatus(UserStatus.ACTIVE);
        user.setEmailVerified(true);
        return users.save(user);
    }

    String loginCookie(String email) throws Exception {
        HttpResponse<String> response = post("/api/auth/login", null, Map.of("account", email, "password", PASSWORD));
        assertThat(response.statusCode()).isEqualTo(200);
        String setCookie = response.headers().firstValue(HttpHeaders.SET_COOKIE).orElseThrow();
        return setCookie.split(";", 2)[0];
    }

    long createApprovedProject(String owner, String admin) throws Exception {
        HttpResponse<String> created = post("/api/workspace/projects", owner, projectPayload());
        assertThat(created.statusCode()).isEqualTo(200);
        long projectId = json(created).get("id").asLong();
        post("/api/workspace/projects/" + projectId + "/submit", owner, null);
        HttpResponse<String> decision = post(
            "/api/admin/projects/reviews/" + projectId + "/decision",
            admin,
            Map.of("decision", "approved")
        );
        assertThat(decision.statusCode()).isEqualTo(200);
        return projectId;
    }

    Map<String, Object> projectPayload() {
        return Map.of(
            "name", "治理项目",
            "summary", "面向乡村学校的科普支教实践。",
            "locations", List.of(Map.of(
                "province", "云南省",
                "centroid", List.of(102.71, 25.05)
            )),
            "category", 0,
            "content", "支教点概况与课程安排。",
            "outcomesPlan", List.of("实践报告一份"),
            "schedule", List.of(Map.of(
                "phase", "前期调研",
                "date", "2026-08-01",
                "endDate", "2026-08-01",
                "locations", List.of(0)
            ))
        );
    }

    long submitOutcome(String owner, long projectId, String title, String url) throws Exception {
        String description = url != null && (url.startsWith("http://") || url.startsWith("https://"))
            ? "实践过程影像记录：" + url
            : "实践过程影像记录。";
        HttpResponse<String> response = postOutcome(
            "/api/workspace/projects/" + projectId + "/outcomes",
            owner,
            Map.of(
                "title", title,
                "type", "image",
                "description", description
            )
        );
        assertThat(response.statusCode()).isEqualTo(200);
        return json(response).get("id").asLong();
    }

    void rejectOutcome(String admin, long outcomeId, String note) throws Exception {
        HttpResponse<String> response = post(
            "/api/admin/outcomes/reviews/" + outcomeId + "/decision",
            admin,
            Map.of("decision", "rejected", "note", note)
        );
        assertThat(response.statusCode()).isEqualTo(200);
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

    HttpResponse<String> postOutcome(String path, String cookie, Object payload) throws Exception {
        MultipartTestBody.Body body = MultipartTestBody.outcome(
            objectMapper,
            payload,
            MultipartTestBody.image("outcome.png"),
            null
        );
        HttpRequest.Builder builder = request(path)
            .header(HttpHeaders.CONTENT_TYPE, body.contentType())
            .POST(body.publisher());
        if (cookie != null) builder.header(HttpHeaders.COOKIE, cookie);
        return client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    HttpResponse<String> put(String path, String cookie, Object payload) throws Exception {
        HttpRequest.Builder builder = request(path).header(HttpHeaders.CONTENT_TYPE, "application/json");
        builder = payload == null
            ? builder.PUT(HttpRequest.BodyPublishers.noBody())
            : builder.PUT(HttpRequest.BodyPublishers.ofString(writeJson(payload)));
        if (cookie != null) builder.header(HttpHeaders.COOKIE, cookie);
        return client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpRequest.Builder request(String path) {
        return HttpRequest.newBuilder(URI.create("http://localhost:" + port + path));
    }

    JsonNode json(HttpResponse<String> response) throws Exception {
        return objectMapper.readTree(response.body());
    }

    private String writeJson(Object payload) throws Exception {
        return objectMapper.writeValueAsString(payload);
    }
}
