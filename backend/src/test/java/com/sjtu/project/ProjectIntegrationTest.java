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
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class ProjectIntegrationTest {

    private static final String PASSWORD = "123456";

    private final HttpClient client = HttpClient.newHttpClient();
    private final ObjectMapper objectMapper = new ObjectMapper();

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

    @Test
    void draftSubmitApproveMakesProjectPublic() throws Exception {
        createUser("student@sjtu.edu.cn", "\u6797\u77e5\u884c", Role.STUDENT);
        createUser("admin@sjtu.edu.cn", "\u5ba1\u6838\u5458", Role.ADMIN);
        String student = loginCookie("student@sjtu.edu.cn");
        String admin = loginCookie("admin@sjtu.edu.cn");

        long id = createProject(student, projectPayload());

        assertThat(bodyList(get("/api/locations", student))).isEmpty();

        HttpResponse<String> submitted = post("/api/workspace/projects/" + id + "/submit", student, null);
        assertThat(submitted.statusCode()).isEqualTo(200);
        assertThat(json(submitted).get("reviewStatus").asText()).isEqualTo("pending");

        JsonNode reviews = json(get("/api/admin/projects/reviews", admin));
        assertThat(reviews).hasSize(1);
        assertThat(reviews.get(0).get("status").asText()).isEqualTo("pending");
        assertThat(reviews.get(0).get("owner").asText()).isEqualTo("\u6797\u77e5\u884c");

        HttpResponse<String> decision = post(
            "/api/admin/projects/reviews/" + id + "/decision",
            admin,
            Map.of("decision", "approved")
        );
        assertThat(decision.statusCode()).isEqualTo(200);
        assertThat(json(decision).get("status").asText()).isEqualTo("approved");

        JsonNode locations = json(get("/api/locations", student));
        assertThat(locations).hasSize(1);
        JsonNode loc = locations.get(0);
        assertThat(loc.get("name").asText()).isEqualTo("\u6ee1\u6ee1\u9879\u76ee");
        assertThat(loc.get("summary").asText()).isNotBlank();
        assertThat(loc.get("centroid").get(0).asDouble()).isEqualTo(109.49);
        assertThat(loc.get("centroid").get(1).asDouble()).isEqualTo(36.59);
        assertThat(loc.get("content")).hasSize(2);

        // 审核通过只进入项目库，尚未上首页地图，需管理员在首页地图配置里策展上图。
        assertThat(bodyList(get("/api/public/map/locations", null))).isEmpty();
    }

    @Test
    void publishedProjectContentAndHomepageTextAreSanitized() throws Exception {
        createUser("student@sjtu.edu.cn", "\u5b66\u751f", Role.STUDENT);
        createUser("admin@sjtu.edu.cn", "\u5ba1\u6838\u5458", Role.ADMIN);
        String student = loginCookie("student@sjtu.edu.cn");
        String admin = loginCookie("admin@sjtu.edu.cn");

        Map<String, Object> payload = new java.util.LinkedHashMap<>(projectPayload());
        payload.put("content", List.of(
            Map.of("type", "block-highlight", "text", "<img src=x onerror=alert(1)>hi <b>ok</b>"),
            Map.of("type", "block-column", "heading", "<span onclick=alert(1)>head</span>")
        ));
        long id = createProject(student, payload);
        submitAndApprove(student, admin, id);

        JsonNode published = json(get("/api/locations/" + id, student));
        String text = published.get("content").get(0).get("text").asText();
        String heading = published.get("content").get(1).get("heading").asText();
        assertThat(text).contains("hi", "<b>ok</b>").doesNotContain("onerror", "<img");
        assertThat(heading).contains("<span>head</span>").doesNotContain("onclick");

        HttpResponse<String> config = put(
            "/api/admin/projects/published/" + id + "/config",
            admin,
            Map.of(
                "onHomepage", true,
                "display", Map.of("text", "<script>alert(1)</script><strong>safe</strong>")
            )
        );
        assertThat(config.statusCode()).isEqualTo(200);

        String homepageText = json(get("/api/public/map/locations", null))
            .get(0).get("content").get(0).get("text").asText();
        assertThat(homepageText).contains("<strong>safe</strong>").doesNotContain("script", "alert(1)");
    }

    @Test
    void overlongProjectNameReturnsValidationError() throws Exception {
        createUser("student@sjtu.edu.cn", "\u5b66\u751f", Role.STUDENT);
        String student = loginCookie("student@sjtu.edu.cn");
        Map<String, Object> payload = new java.util.LinkedHashMap<>(projectPayload());
        payload.put("name", "x".repeat(121));

        HttpResponse<String> response = post("/api/workspace/projects", student, payload);

        assertThat(response.statusCode()).isEqualTo(400);
        assertThat(json(response).get("error").asText()).isEqualTo("VALIDATION_FAILED");
    }

    @Test
    void overlongNestedDisplayTitleReturnsValidationError() throws Exception {
        createUser("student@sjtu.edu.cn", "\u5b66\u751f", Role.STUDENT);
        createUser("admin@sjtu.edu.cn", "\u5ba1\u6838\u5458", Role.ADMIN);
        String student = loginCookie("student@sjtu.edu.cn");
        String admin = loginCookie("admin@sjtu.edu.cn");
        long id = createProject(student, projectPayload());
        submitAndApprove(student, admin, id);

        HttpResponse<String> response = put(
            "/api/admin/projects/published/" + id + "/config",
            admin,
            Map.of("onHomepage", true, "display", Map.of("title", "x".repeat(121)))
        );

        assertThat(response.statusCode()).isEqualTo(400);
        assertThat(json(response).get("error").asText()).isEqualTo("VALIDATION_FAILED");
    }

    @Test
    void homepageConfigCuratesMapAndOverridesDisplay() throws Exception {
        createUser("student@sjtu.edu.cn", "\u6797\u77e5\u884c", Role.STUDENT);
        createUser("admin@sjtu.edu.cn", "\u5ba1\u6838\u5458", Role.ADMIN);
        String student = loginCookie("student@sjtu.edu.cn");
        String admin = loginCookie("admin@sjtu.edu.cn");

        long id = createProject(student, projectPayload());
        submitAndApprove(student, admin, id);

        JsonNode published = json(get("/api/admin/projects/published", admin));
        assertThat(published).hasSize(1);
        JsonNode item = published.get(0);
        assertThat(item.get("id").asText()).isEqualTo(String.valueOf(id));
        assertThat(item.get("onHomepage").asBoolean()).isFalse();
        assertThat(item.get("images")).hasSize(1);
        assertThat(item.get("images").get(0).get("id").asText()).isEqualTo("img-1");

        HttpResponse<String> config = put(
            "/api/admin/projects/published/" + id + "/config",
            admin,
            Map.of(
                "onHomepage", true,
                "display", Map.of(
                    "title", "\u5ef6\u5b89\u00b7\u7ea2\u8272\u7814\u5b66",
                    "summary", "\u91cd\u8d70\u9769\u547d\u65e7\u5740",
                    "text", "",
                    "imageId", "img-1"
                )
            )
        );
        assertThat(config.statusCode()).isEqualTo(200);
        assertThat(json(config).get("onHomepage").asBoolean()).isTrue();

        JsonNode publicMap = json(get("/api/public/map/locations", null));
        assertThat(publicMap).hasSize(1);
        assertThat(publicMap.get(0).get("id").asText()).isEqualTo(String.valueOf(id));
        assertThat(publicMap.get(0).get("name").asText()).isEqualTo("\u5ef6\u5b89\u00b7\u7ea2\u8272\u7814\u5b66");
        assertThat(publicMap.get(0).get("summary").asText()).isEqualTo("\u91cd\u8d70\u9769\u547d\u65e7\u5740");
        assertThat(publicMap.get(0).get("cover").asText()).isEqualTo("/img/tower.svg");
    }

    @Test
    void managedListingTogglesLibraryVisibility() throws Exception {
        createUser("student@sjtu.edu.cn", "\u6797\u77e5\u884c", Role.STUDENT);
        createUser("admin@sjtu.edu.cn", "\u5ba1\u6838\u5458", Role.ADMIN);
        String student = loginCookie("student@sjtu.edu.cn");
        String admin = loginCookie("admin@sjtu.edu.cn");

        long id = createProject(student, projectPayload());
        submitAndApprove(student, admin, id);

        JsonNode managed = json(get("/api/admin/projects/managed", admin));
        assertThat(managed).hasSize(1);
        assertThat(managed.get(0).get("status").asText()).isEqualTo("online");
        assertThat(managed.get(0).get("owner").asText()).isEqualTo("\u6797\u77e5\u884c");

        assertThat(json(get("/api/locations", student))).hasSize(1);

        HttpResponse<String> offline = put(
            "/api/admin/projects/managed/" + id + "/status",
            admin,
            Map.of("status", "offline")
        );
        assertThat(offline.statusCode()).isEqualTo(200);
        assertThat(json(offline).get("status").asText()).isEqualTo("offline");

        assertThat(bodyList(get("/api/locations", student))).isEmpty();
        assertThat(bodyList(get("/api/public/map/locations", null))).isEmpty();
    }

    @Test
    void rejectRequiresNoteAndKeepsProjectUnpublished() throws Exception {
        createUser("student@sjtu.edu.cn", "\u5b66\u751f", Role.STUDENT);
        createUser("admin@sjtu.edu.cn", "\u5ba1\u6838\u5458", Role.ADMIN);
        String student = loginCookie("student@sjtu.edu.cn");
        String admin = loginCookie("admin@sjtu.edu.cn");

        long id = createProject(student, projectPayload());
        post("/api/workspace/projects/" + id + "/submit", student, null);

        HttpResponse<String> missingNote = post(
            "/api/admin/projects/reviews/" + id + "/decision",
            admin,
            Map.of("decision", "rejected")
        );
        assertThat(missingNote.statusCode()).isEqualTo(400);

        HttpResponse<String> rejected = post(
            "/api/admin/projects/reviews/" + id + "/decision",
            admin,
            Map.of("decision", "rejected", "note", "\u8d44\u6599\u4e0d\u8db3")
        );
        assertThat(rejected.statusCode()).isEqualTo(200);
        assertThat(json(rejected).get("status").asText()).isEqualTo("rejected");

        assertThat(bodyList(get("/api/locations", student))).isEmpty();
    }

    @Test
    void enforcesAuthenticationAndOwnership() throws Exception {
        createUser("student@sjtu.edu.cn", "\u5b66\u751f\u4e00", Role.STUDENT);
        createUser("other@sjtu.edu.cn", "\u5b66\u751f\u4e8c", Role.STUDENT);
        String student = loginCookie("student@sjtu.edu.cn");
        String other = loginCookie("other@sjtu.edu.cn");

        assertThat(get("/api/locations", null).statusCode()).isEqualTo(401);
        assertThat(get("/api/admin/projects/reviews", student).statusCode()).isEqualTo(403);

        long id = createProject(student, projectPayload());
        HttpResponse<String> foreignEdit = put("/api/workspace/projects/" + id, other, projectPayload());
        assertThat(foreignEdit.statusCode()).isEqualTo(404);
    }

    @Test
    void emptyCatalogsAndHonest404ForLoggedInUsers() throws Exception {
        createUser("student@sjtu.edu.cn", "\u5b66\u751f", Role.STUDENT);
        createUser("admin@sjtu.edu.cn", "\u5ba1\u6838\u5458", Role.ADMIN);
        String student = loginCookie("student@sjtu.edu.cn");
        String admin = loginCookie("admin@sjtu.edu.cn");

        // 未登录仍然是 401。
        assertThat(get("/api/activities", null).statusCode()).isEqualTo(401);
        assertThat(get("/api/results", null).statusCode()).isEqualTo(401);

        // 尚无活动/成果数据时，登录后拿到空列表而不是被误判为未登录。
        assertThat(bodyList(get("/api/activities", student))).isEmpty();
        assertThat(bodyList(get("/api/results", student))).isEmpty();

        HttpResponse<String> missingResult = get("/api/results/999", student);
        assertThat(missingResult.statusCode()).isEqualTo(404);
        assertThat(json(missingResult).get("error").asText()).isEqualTo("RESULT_NOT_FOUND");

        long id = createProject(student, projectPayload());
        submitAndApprove(student, admin, id);
        assertThat(bodyList(get("/api/locations/" + id + "/activities", student))).isEmpty();
        assertThat(bodyList(get("/api/locations/" + id + "/results", student))).isEmpty();

        // 已登录访问不存在的路径必须是 404，不能被伪装成 401 触发前端强制跳登录。
        HttpResponse<String> unknown = get("/api/nonexistent", student);
        assertThat(unknown.statusCode()).isEqualTo(404);
        assertThat(json(unknown).get("error").asText()).isEqualTo("NOT_FOUND");
    }

    @Test
    void workspaceStatsCountsOwnProjects() throws Exception {
        createUser("student@sjtu.edu.cn", "\u5b66\u751f", Role.STUDENT);
        String student = loginCookie("student@sjtu.edu.cn");
        createProject(student, projectPayload());
        createProject(student, projectPayload());

        JsonNode stats = json(get("/api/workspace/projects/stats", student));
        assertThat(stats.get("projectCount").asLong()).isEqualTo(2);
        assertThat(stats.get("ongoingCount").asLong()).isEqualTo(2);
        assertThat(stats.get("pendingApplications").asLong()).isEqualTo(0);
        assertThat(stats.get("pendingOutcomes").asLong()).isEqualTo(0);
    }

    private Map<String, Object> projectPayload() {
        return Map.of(
            "name", "\u6ee1\u6ee1\u9879\u76ee",
            "summary", "\u8d70\u8fdb\u9769\u547d\u5723\u5730\u5f00\u5c55\u7ea2\u8272\u6559\u80b2\u5b9e\u8df5\u3002",
            "province", "\u9655\u897f\u7701",
            "centroid", List.of(109.49, 36.59),
            "category", 0,
            "content", List.of(
                Map.of("type", "block-highlight", "text", "\u5b9d\u5854\u5c71"),
                Map.of("type", "block-image", "url", "/img/tower.svg", "heading", "\u5b9d\u5854\u5c71\u5408\u5f71")
            )
        );
    }

    private void submitAndApprove(String student, String admin, long id) throws Exception {
        post("/api/workspace/projects/" + id + "/submit", student, null);
        HttpResponse<String> decision = post(
            "/api/admin/projects/reviews/" + id + "/decision",
            admin,
            Map.of("decision", "approved")
        );
        assertThat(decision.statusCode()).isEqualTo(200);
    }

    private long createProject(String cookie, Map<String, Object> payload) throws Exception {
        HttpResponse<String> response = post("/api/workspace/projects", cookie, payload);
        assertThat(response.statusCode()).isEqualTo(200);
        return json(response).get("id").asLong();
    }

    private void createUser(String email, String name, Role role) {
        User user = new User();
        user.setName(name);
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(PASSWORD));
        user.setRole(role);
        user.setStatus(UserStatus.ACTIVE);
        user.setEmailVerified(true);
        users.save(user);
    }

    private String loginCookie(String email) throws Exception {
        HttpResponse<String> response = post("/api/auth/login", null, Map.of("account", email, "password", PASSWORD));
        assertThat(response.statusCode()).isEqualTo(200);
        String setCookie = response.headers().firstValue(HttpHeaders.SET_COOKIE).orElseThrow();
        return setCookie.split(";", 2)[0];
    }

    private HttpResponse<String> get(String path, String cookie) throws Exception {
        HttpRequest.Builder builder = request(path).GET();
        if (cookie != null) builder.header(HttpHeaders.COOKIE, cookie);
        return client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> post(String path, String cookie, Object payload) throws Exception {
        HttpRequest.Builder builder = request(path).header(HttpHeaders.CONTENT_TYPE, "application/json");
        builder = payload == null
            ? builder.POST(HttpRequest.BodyPublishers.noBody())
            : builder.POST(HttpRequest.BodyPublishers.ofString(writeJson(payload)));
        if (cookie != null) builder.header(HttpHeaders.COOKIE, cookie);
        return client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> put(String path, String cookie, Object payload) throws Exception {
        HttpRequest.Builder builder = request(path)
            .header(HttpHeaders.CONTENT_TYPE, "application/json")
            .PUT(HttpRequest.BodyPublishers.ofString(writeJson(payload)));
        if (cookie != null) builder.header(HttpHeaders.COOKIE, cookie);
        return client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpRequest.Builder request(String path) {
        return HttpRequest.newBuilder(URI.create("http://localhost:" + port + path));
    }

    private JsonNode json(HttpResponse<String> response) throws Exception {
        return objectMapper.readTree(response.body());
    }

    private List<JsonNode> bodyList(HttpResponse<String> response) throws Exception {
        JsonNode node = json(response);
        return objectMapper.convertValue(node, new com.fasterxml.jackson.core.type.TypeReference<List<JsonNode>>() {});
    }

    private String writeJson(Object payload) throws Exception {
        return objectMapper.writeValueAsString(payload);
    }
}
