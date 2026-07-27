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
        createUser("student@sjtu.edu.cn", "林知行", Role.STUDENT);
        createUser("admin@sjtu.edu.cn", "审核员", Role.ADMIN);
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
        assertThat(reviews.get(0).get("owner").asText()).isEqualTo("林知行");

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
        assertThat(loc.get("name").asText()).isEqualTo("满满项目");
        assertThat(loc.get("summary").asText()).isNotBlank();
        assertThat(loc.get("centroid").get(0).asDouble()).isEqualTo(109.49);
        assertThat(loc.get("centroid").get(1).asDouble()).isEqualTo(36.59);
        assertThat(loc.get("content")).hasSize(2);

        // 审核通过只进入项目库，尚未上首页地图，需管理员在首页地图配置里策展上图。
        assertThat(bodyList(get("/api/public/map/locations", null))).isEmpty();
    }

    @Test
    void publishedProjectContentAndHomepageTextAreSanitized() throws Exception {
        createUser("student@sjtu.edu.cn", "学生", Role.STUDENT);
        createUser("admin@sjtu.edu.cn", "审核员", Role.ADMIN);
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
        createUser("student@sjtu.edu.cn", "学生", Role.STUDENT);
        String student = loginCookie("student@sjtu.edu.cn");
        Map<String, Object> payload = new java.util.LinkedHashMap<>(projectPayload());
        payload.put("name", "x".repeat(121));

        HttpResponse<String> response = post("/api/workspace/projects", student, payload);

        assertThat(response.statusCode()).isEqualTo(400);
        assertThat(json(response).get("error").asText()).isEqualTo("VALIDATION_FAILED");
    }

    @Test
    void overlongNestedDisplayTitleReturnsValidationError() throws Exception {
        createUser("student@sjtu.edu.cn", "学生", Role.STUDENT);
        createUser("admin@sjtu.edu.cn", "审核员", Role.ADMIN);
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
        createUser("student@sjtu.edu.cn", "林知行", Role.STUDENT);
        createUser("admin@sjtu.edu.cn", "审核员", Role.ADMIN);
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
                    "title", "延安·红色研学",
                    "summary", "重走革命旧址",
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
        assertThat(publicMap.get(0).get("name").asText()).isEqualTo("延安·红色研学");
        assertThat(publicMap.get(0).get("summary").asText()).isEqualTo("重走革命旧址");
        assertThat(publicMap.get(0).get("cover").asText()).isEqualTo("/img/tower.svg");
    }

    @Test
    void managedListingTogglesLibraryVisibility() throws Exception {
        createUser("student@sjtu.edu.cn", "林知行", Role.STUDENT);
        createUser("admin@sjtu.edu.cn", "审核员", Role.ADMIN);
        String student = loginCookie("student@sjtu.edu.cn");
        String admin = loginCookie("admin@sjtu.edu.cn");

        long id = createProject(student, projectPayload());
        submitAndApprove(student, admin, id);

        JsonNode managed = json(get("/api/admin/projects/managed", admin));
        assertThat(managed).hasSize(1);
        assertThat(managed.get(0).get("status").asText()).isEqualTo("online");
        assertThat(managed.get(0).get("owner").asText()).isEqualTo("林知行");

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
        createUser("student@sjtu.edu.cn", "学生", Role.STUDENT);
        createUser("admin@sjtu.edu.cn", "审核员", Role.ADMIN);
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
            Map.of("decision", "rejected", "note", "资料不足")
        );
        assertThat(rejected.statusCode()).isEqualTo(200);
        assertThat(json(rejected).get("status").asText()).isEqualTo("rejected");

        assertThat(bodyList(get("/api/locations", student))).isEmpty();
    }

    @Test
    void enforcesAuthenticationAndOwnership() throws Exception {
        createUser("student@sjtu.edu.cn", "学生一", Role.STUDENT);
        createUser("other@sjtu.edu.cn", "学生二", Role.STUDENT);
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
        createUser("student@sjtu.edu.cn", "学生", Role.STUDENT);
        createUser("admin@sjtu.edu.cn", "审核员", Role.ADMIN);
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
    void fullDeclarationSnapshotRoundTrip() throws Exception {
        createUser("student@sjtu.edu.cn", "学生", Role.STUDENT);
        String student = loginCookie("student@sjtu.edu.cn");

        Map<String, Object> payload = new java.util.LinkedHashMap<>(projectPayload());
        payload.put("adcode", 610000);
        payload.put("city", "延安市");
        payload.put("cityAdcode", 610600);
        payload.put("school", "交通大学");
        payload.put("cover", "/img/tower.svg");
        long id = createProject(student, payload);

        HttpResponse<String> saved = put("/api/workspace/projects/" + id, student, payload);
        assertThat(saved.statusCode()).isEqualTo(200);

        // 保存后再保存同一快照，各申报字段不得被清空（防 PUT 覆盖回归）。
        HttpResponse<String> savedAgain = put("/api/workspace/projects/" + id, student, payload);
        assertThat(savedAgain.statusCode()).isEqualTo(200);

        JsonNode detail = json(get("/api/workspace/projects/" + id, student));
        assertThat(detail.get("name").asText()).isEqualTo("满满项目");
        assertThat(detail.get("summary").asText()).isNotBlank();
        assertThat(detail.get("province").asText()).isEqualTo("陕西省");
        assertThat(detail.get("adcode").asInt()).isEqualTo(610000);
        assertThat(detail.get("city").asText()).isEqualTo("延安市");
        assertThat(detail.get("cityAdcode").asInt()).isEqualTo(610600);
        assertThat(detail.get("centroid").get(0).asDouble()).isEqualTo(109.49);
        assertThat(detail.get("school").asText()).isEqualTo("交通大学");
        assertThat(detail.get("cover").asText()).isEqualTo("/img/tower.svg");
        assertThat(detail.get("content")).hasSize(2);
        assertThat(detail.get("outcomesPlan")).hasSize(1);
        assertThat(detail.get("schedule")).hasSize(1);
        assertThat(detail.get("reviewStatus").asText()).isEqualTo("draft");
    }

    @Test
    void submitRejectsIncompleteDraft() throws Exception {
        createUser("student@sjtu.edu.cn", "学生", Role.STUDENT);
        String student = loginCookie("student@sjtu.edu.cn");
        long id = createProject(student, Map.of("name", "只有名字"));

        HttpResponse<String> submitted = post("/api/workspace/projects/" + id + "/submit", student, null);

        assertThat(submitted.statusCode()).isEqualTo(400);
        assertThat(json(submitted).get("error").asText()).isEqualTo("PROJECT_INCOMPLETE");
        assertThat(json(submitted).get("message").asText()).isEqualTo("申报材料不完整");
    }

    @Test
    void rejectedProjectExposesReviewNoteInWorkspace() throws Exception {
        createUser("student@sjtu.edu.cn", "学生", Role.STUDENT);
        createUser("admin@sjtu.edu.cn", "审核员", Role.ADMIN);
        String student = loginCookie("student@sjtu.edu.cn");
        String admin = loginCookie("admin@sjtu.edu.cn");

        long id = createProject(student, projectPayload());
        post("/api/workspace/projects/" + id + "/submit", student, null);
        post(
            "/api/admin/projects/reviews/" + id + "/decision",
            admin,
            Map.of("decision", "rejected", "note", "资料不足")
        );

        JsonNode detail = json(get("/api/workspace/projects/" + id, student));
        assertThat(detail.get("reviewStatus").asText()).isEqualTo("rejected");
        assertThat(detail.get("reviewNote").asText()).isEqualTo("资料不足");
    }

    @Test
    void reviewDetailCarriesDeclarationMaterials() throws Exception {
        createUser("student@sjtu.edu.cn", "学生", Role.STUDENT);
        createUser("admin@sjtu.edu.cn", "审核员", Role.ADMIN);
        String student = loginCookie("student@sjtu.edu.cn");
        String admin = loginCookie("admin@sjtu.edu.cn");

        Map<String, Object> payload = new java.util.LinkedHashMap<>(projectPayload());
        payload.put("city", "延安市");
        payload.put("school", "交通大学");
        payload.put("cover", "/img/tower.svg");
        long id = createProject(student, payload);
        post("/api/workspace/projects/" + id + "/submit", student, null);

        JsonNode detail = json(get("/api/admin/projects/reviews/" + id, admin));
        assertThat(detail.get("city").asText()).isEqualTo("延安市");
        assertThat(detail.get("school").asText()).isEqualTo("交通大学");
        assertThat(detail.get("cover").asText()).isEqualTo("/img/tower.svg");
        assertThat(detail.get("content")).hasSize(2);
        assertThat(detail.get("outcomesPlan")).hasSize(1);
        assertThat(detail.get("schedule")).hasSize(1);
        assertThat(detail.has("members")).isFalse();
    }

    @Test
    void workspaceStatsCountsOwnProjects() throws Exception {
        createUser("student@sjtu.edu.cn", "学生", Role.STUDENT);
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
            "name", "满满项目",
            "summary", "走进革命圣地开展红色教育实践。",
            "province", "陕西省",
            "centroid", List.of(109.49, 36.59),
            "category", 0,
            "content", List.of(
                Map.of("type", "block-highlight", "text", "宝塔山"),
                Map.of("type", "block-image", "url", "/img/tower.svg", "heading", "宝塔山合影")
            ),
            "outcomesPlan", List.of("实践报告一份"),
            "schedule", List.of(Map.of("phase", "前期调研", "date", "2026-08-01"))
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
