package com.sjtu.activity;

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
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;

// 活动相关集成测试的公共脚手架：建号、登录、立项、建活动与 HTTP 调用，用例只关心断言。
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
abstract class ActivityApiSupport {

    protected static final String PASSWORD = "123456";

    private final HttpClient client = HttpClient.newHttpClient();
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Value("${local.server.port}")
    protected int port;

    @Autowired
    protected RegistrationRepository registrations;

    @Autowired
    protected ActivityRepository activities;

    @Autowired
    protected OutcomeRepository outcomes;

    @Autowired
    protected ProjectRepository projects;

    @Autowired
    protected ProjectMembershipRepository memberships;

    @Autowired
    protected UserRepository users;

    @Autowired
    protected AuthSessionRepository sessions;

    @Autowired
    protected PasswordEncoder passwordEncoder;

    @BeforeEach
    void cleanDatabase() {
        registrations.deleteAll();
        activities.deleteAll();
        outcomes.deleteAll();
        memberships.deleteAll();
        projects.deleteAll();
        sessions.deleteAll();
        users.deleteAll();
    }

    protected Map<String, Object> activityPayload(String title, int capacity) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("title", title);
        LocalDate start = LocalDate.now(ZoneId.of("Asia/Shanghai")).plusDays(7);
        payload.put("date", start.toString());
        payload.put("endDate", start.plusDays(2).toString());
        payload.put("place", "延安市宝塔山");
        payload.put("capacity", capacity);
        payload.put("description", "实地走访与口述采访。");
        payload.put("locationSeqs", List.of(0));
        return payload;
    }

    protected Map<String, Object> registrationPayload(String name) {
        return Map.of(
            "name", name,
            "studentId", "523030910001",
            "contact", "13800000000",
            "note", "希望参加"
        );
    }

    protected long createActivity(String cookie, long projectId, Map<String, Object> payload) throws Exception {
        HttpResponse<String> response = post("/api/workspace/projects/" + projectId + "/activities", cookie, payload);
        assertThat(response.statusCode()).isEqualTo(200);
        return json(response).get("id").asLong();
    }

    protected Map<String, Object> projectPayload() {
        return Map.of(
            "name", "满满项目",
            "summary", "走进革命圣地开展红色教育实践。",
            "locations", List.of(Map.of(
                "province", "陕西省",
                "centroid", List.of(109.49, 36.59)
            )),
            "category", 0,
            "content", "## 宝塔山\n\n![宝塔山合影](/img/tower.svg)",
            "outcomesPlan", List.of("实践报告一份"),
            "schedule", List.of(Map.of(
                "phase", "前期调研",
                "date", LocalDate.now(ZoneId.of("Asia/Shanghai")).minusDays(3).toString(),
                "endDate", LocalDate.now(ZoneId.of("Asia/Shanghai")).plusDays(30).toString(),
                "locations", List.of(0)
            ))
        );
    }

    protected void submitAndApprove(String owner, String admin, long id) throws Exception {
        HttpResponse<String> decision = post(
            "/api/admin/projects/reviews/" + id + "/decision",
            admin,
            Map.of("decision", "approved")
        );
        assertThat(decision.statusCode()).isEqualTo(200);
    }

    protected void inviteAndAccept(String owner, String member, long projectId, String email) throws Exception {
        HttpResponse<String> invitation = post(
            "/api/workspace/projects/" + projectId + "/member-invitations",
            owner,
            Map.of("email", email)
        );
        assertThat(invitation.statusCode()).isEqualTo(200);
        long membershipId = json(invitation).get("id").asLong();
        assertThat(post(
            "/api/workspace/project-invitations/" + membershipId + "/accept",
            member,
            null
        ).statusCode()).isEqualTo(200);
    }

    protected long createProject(String cookie, Map<String, Object> payload) throws Exception {
        HttpResponse<String> response = post("/api/workspace/projects/submit", cookie, payload);
        assertThat(response.statusCode()).isEqualTo(200);
        return json(response).get("id").asLong();
    }

    protected void createUser(String email, String name, Role role) {
        User user = new User();
        user.setName(name);
        user.setStudentId(email.equals("student@sjtu.edu.cn") ? "523030910001" : String.valueOf(Integer.toUnsignedLong(email.hashCode())));
        user.setPhone("13800000000");
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(PASSWORD));
        user.setRole(role);
        user.setStatus(UserStatus.ACTIVE);
        user.setEmailVerified(true);
        users.save(user);
    }

    protected String loginCookie(String email) throws Exception {
        HttpResponse<String> response = post("/api/auth/login", null, Map.of("account", email, "password", PASSWORD));
        assertThat(response.statusCode()).isEqualTo(200);
        String setCookie = response.headers().firstValue(HttpHeaders.SET_COOKIE).orElseThrow();
        return setCookie.split(";", 2)[0];
    }

    protected HttpResponse<String> get(String path, String cookie) throws Exception {
        HttpRequest.Builder builder = request(path).GET();
        if (cookie != null) builder.header(HttpHeaders.COOKIE, cookie);
        return client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    protected HttpResponse<String> post(String path, String cookie, Object payload) throws Exception {
        HttpRequest.Builder builder = request(path).header(HttpHeaders.CONTENT_TYPE, "application/json");
        builder = payload == null
            ? builder.POST(HttpRequest.BodyPublishers.noBody())
            : builder.POST(HttpRequest.BodyPublishers.ofString(writeJson(payload)));
        if (cookie != null) builder.header(HttpHeaders.COOKIE, cookie);
        return client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    protected HttpResponse<String> put(String path, String cookie, Object payload) throws Exception {
        HttpRequest.Builder builder = request(path)
            .header(HttpHeaders.CONTENT_TYPE, "application/json")
            .PUT(HttpRequest.BodyPublishers.ofString(writeJson(payload)));
        if (cookie != null) builder.header(HttpHeaders.COOKIE, cookie);
        return client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    protected HttpResponse<String> patch(String path, String cookie, Object payload) throws Exception {
        HttpRequest.Builder builder = request(path)
            .header(HttpHeaders.CONTENT_TYPE, "application/json")
            .method("PATCH", HttpRequest.BodyPublishers.ofString(writeJson(payload)));
        if (cookie != null) builder.header(HttpHeaders.COOKIE, cookie);
        return client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    protected HttpResponse<String> delete(String path, String cookie) throws Exception {
        HttpRequest.Builder builder = request(path).DELETE();
        if (cookie != null) builder.header(HttpHeaders.COOKIE, cookie);
        return client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    protected HttpRequest.Builder request(String path) {
        return HttpRequest.newBuilder(URI.create("http://localhost:" + port + path));
    }

    protected JsonNode json(HttpResponse<String> response) throws Exception {
        return objectMapper.readTree(response.body());
    }

    protected List<JsonNode> bodyList(HttpResponse<String> response) throws Exception {
        JsonNode node = json(response);
        return objectMapper.convertValue(node, new com.fasterxml.jackson.core.type.TypeReference<List<JsonNode>>() {});
    }

    protected String writeJson(Object payload) throws Exception {
        return objectMapper.writeValueAsString(payload);
    }
}
