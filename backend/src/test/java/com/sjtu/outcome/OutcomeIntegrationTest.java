package com.sjtu.outcome;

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
import java.util.HashMap;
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
class OutcomeIntegrationTest {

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
    void submitReviewApproveMakesOutcomePublic() throws Exception {
        createUser("owner@sjtu.edu.cn", "\u8d1f\u8d23\u4eba", Role.STUDENT);
        createUser("admin@sjtu.edu.cn", "\u5ba1\u6838\u5458", Role.ADMIN);
        String owner = loginCookie("owner@sjtu.edu.cn");
        String admin = loginCookie("admin@sjtu.edu.cn");

        long projectId = createProject(owner, projectPayload());
        submitAndApprove(owner, admin, projectId);

        HttpResponse<String> submitted = post(
            "/api/workspace/projects/" + projectId + "/outcomes",
            owner,
            outcomePayload("\u5b9e\u8df5\u7eaa\u5f55\u7247")
        );
        assertThat(submitted.statusCode()).isEqualTo(200);
        JsonNode outcome = json(submitted);
        assertThat(outcome.get("status").asText()).isEqualTo("pending");
        long outcomeId = outcome.get("id").asLong();

        // 待审时不出现在公开成果库。
        assertThat(bodyList(get("/api/results", owner))).isEmpty();

        JsonNode reviews = json(get("/api/admin/outcomes/reviews", admin));
        assertThat(reviews).hasSize(1);
        assertThat(reviews.get(0).get("status").asText()).isEqualTo("pending");
        assertThat(reviews.get(0).get("project").asText()).isEqualTo("\u6ee1\u6ee1\u9879\u76ee");
        assertThat(reviews.get(0).get("submittedBy").asText()).isEqualTo("\u8d1f\u8d23\u4eba");

        JsonNode detail = json(get("/api/admin/outcomes/reviews/" + outcomeId, admin));
        assertThat(detail.get("sourceUrl").asText()).isEqualTo("/img/record.jpg");

        HttpResponse<String> approved = post(
            "/api/admin/outcomes/reviews/" + outcomeId + "/decision",
            admin,
            Map.of("decision", "approved")
        );
        assertThat(approved.statusCode()).isEqualTo(200);
        assertThat(json(approved).get("status").asText()).isEqualTo("approved");

        // 通过后进入成果库、详情与项目成果页。
        JsonNode results = json(get("/api/results", owner));
        assertThat(results).hasSize(1);
        assertThat(results.get(0).get("id").asText()).isEqualTo(String.valueOf(outcomeId));
        assertThat(results.get(0).get("locationId").asText()).isEqualTo(String.valueOf(projectId));
        assertThat(results.get(0).get("thumbnail").asText()).isEqualTo("/img/record-cover.jpg");
        assertThat(results.get(0).get("date").asText()).isNotBlank();

        assertThat(get("/api/results/" + outcomeId, owner).statusCode()).isEqualTo(200);
        assertThat(json(get("/api/locations/" + projectId + "/results", owner))).hasSize(1);

        // 工作台侧状态与统计同步。
        JsonNode mine = json(get("/api/workspace/projects/" + projectId, owner));
        assertThat(mine.get("outcomes")).hasSize(1);
        assertThat(mine.get("outcomes").get(0).get("status").asText()).isEqualTo("approved");
        assertThat(json(get("/api/workspace/projects/stats", owner)).get("pendingOutcomes").asLong()).isEqualTo(0);
    }

    @Test
    void rejectionRequiresNoteAndAllowsResubmit() throws Exception {
        createUser("owner@sjtu.edu.cn", "\u8d1f\u8d23\u4eba", Role.STUDENT);
        createUser("admin@sjtu.edu.cn", "\u5ba1\u6838\u5458", Role.ADMIN);
        String owner = loginCookie("owner@sjtu.edu.cn");
        String admin = loginCookie("admin@sjtu.edu.cn");

        long projectId = createProject(owner, projectPayload());
        submitAndApprove(owner, admin, projectId);
        long outcomeId = submitOutcome(owner, projectId, outcomePayload("\u5f85\u9a73\u6210\u679c"));

        // 待审成果不可重新提交。
        HttpResponse<String> resubmitPending = post(
            "/api/workspace/projects/" + projectId + "/outcomes/" + outcomeId + "/resubmit",
            owner,
            outcomePayload("待驳成果")
        );
        assertThat(resubmitPending.statusCode()).isEqualTo(409);
        assertThat(json(resubmitPending).get("error").asText()).isEqualTo("OUTCOME_NOT_RESUBMITTABLE");

        // 驳回必须填写意见。
        HttpResponse<String> missingNote = post(
            "/api/admin/outcomes/reviews/" + outcomeId + "/decision",
            admin,
            Map.of("decision", "rejected")
        );
        assertThat(missingNote.statusCode()).isEqualTo(400);
        assertThat(json(missingNote).get("error").asText()).isEqualTo("REVIEW_NOTE_REQUIRED");

        HttpResponse<String> rejected = post(
            "/api/admin/outcomes/reviews/" + outcomeId + "/decision",
            admin,
            Map.of("decision", "rejected", "note", "  \u7d20\u6750\u4e0d\u6e05\u6670  ")
        );
        assertThat(rejected.statusCode()).isEqualTo(200);
        assertThat(json(rejected).get("status").asText()).isEqualTo("rejected");
        assertThat(json(rejected).get("reviewNote").asText()).isEqualTo("\u7d20\u6750\u4e0d\u6e05\u6670");

        // 被驳回后可重新提交，回到待审并清掉旧审核记录。
        Map<String, Object> edited = outcomePayload("修改后的成果");
        edited.put("url", "/img/record-v2.jpg");
        edited.put("description", "补充清晰素材后的说明。");
        HttpResponse<String> resubmitted = post(
            "/api/workspace/projects/" + projectId + "/outcomes/" + outcomeId + "/resubmit",
            owner,
            edited
        );
        assertThat(resubmitted.statusCode()).isEqualTo(200);
        assertThat(json(resubmitted).get("status").asText()).isEqualTo("pending");
        assertThat(json(resubmitted).get("title").asText()).isEqualTo("修改后的成果");
        assertThat(json(resubmitted).get("url").asText()).isEqualTo("/img/record-v2.jpg");
        assertThat(json(resubmitted).get("description").asText()).isEqualTo("补充清晰素材后的说明。");
        assertThat(json(resubmitted).get("reviewNote").isNull()).isTrue();

        JsonNode detail = json(get("/api/admin/outcomes/reviews/" + outcomeId, admin));
        assertThat(detail.get("status").asText()).isEqualTo("pending");

        // 重复裁决拦截。
        assertThat(post(
            "/api/admin/outcomes/reviews/" + outcomeId + "/decision",
            admin,
            Map.of("decision", "approved")
        ).statusCode()).isEqualTo(200);
        HttpResponse<String> decidedTwice = post(
            "/api/admin/outcomes/reviews/" + outcomeId + "/decision",
            admin,
            Map.of("decision", "approved")
        );
        assertThat(decidedTwice.statusCode()).isEqualTo(409);
        assertThat(json(decidedTwice).get("error").asText()).isEqualTo("OUTCOME_NOT_PENDING");
    }

    @Test
    void offlineProjectHidesApprovedOutcomes() throws Exception {
        createUser("owner@sjtu.edu.cn", "\u8d1f\u8d23\u4eba", Role.STUDENT);
        createUser("admin@sjtu.edu.cn", "\u5ba1\u6838\u5458", Role.ADMIN);
        String owner = loginCookie("owner@sjtu.edu.cn");
        String admin = loginCookie("admin@sjtu.edu.cn");

        long projectId = createProject(owner, projectPayload());
        submitAndApprove(owner, admin, projectId);
        long outcomeId = submitOutcome(owner, projectId, outcomePayload("\u4e0b\u7ebf\u6d4b\u8bd5"));
        approveOutcome(admin, outcomeId);

        assertThat(json(get("/api/results", owner))).hasSize(1);

        assertThat(put(
            "/api/admin/projects/managed/" + projectId + "/status",
            admin,
            Map.of("status", "offline")
        ).statusCode()).isEqualTo(200);

        assertThat(bodyList(get("/api/results", owner))).isEmpty();
        HttpResponse<String> hidden = get("/api/results/" + outcomeId, owner);
        assertThat(hidden.statusCode()).isEqualTo(404);
        assertThat(json(hidden).get("error").asText()).isEqualTo("RESULT_NOT_FOUND");
        assertThat(get("/api/locations/" + projectId + "/results", owner).statusCode()).isEqualTo(404);
    }

    @Test
    void permissionAndValidationBoundaries() throws Exception {
        createUser("owner@sjtu.edu.cn", "\u8d1f\u8d23\u4eba", Role.STUDENT);
        createUser("other@sjtu.edu.cn", "\u5916\u4eba", Role.STUDENT);
        createUser("admin@sjtu.edu.cn", "\u5ba1\u6838\u5458", Role.ADMIN);
        String owner = loginCookie("owner@sjtu.edu.cn");
        String other = loginCookie("other@sjtu.edu.cn");
        String admin = loginCookie("admin@sjtu.edu.cn");

        long projectId = createProject(owner, projectPayload());
        submitAndApprove(owner, admin, projectId);

        // 学生角色访问审核端点被拒。
        assertThat(get("/api/admin/outcomes/reviews", owner).statusCode()).isEqualTo(403);
        assertThat(get("/api/admin/reviews/records", owner).statusCode()).isEqualTo(403);

        // 他人项目提交按 404 处理。
        assertThat(post("/api/workspace/projects/" + projectId + "/outcomes", other, outcomePayload("x"))
            .statusCode()).isEqualTo(404);

        // 危险协议与非法类型拦截。
        Map<String, Object> badUrl = outcomePayload("\u975e\u6cd5\u94fe\u63a5");
        badUrl.put("url", "javascript:alert(1)");
        HttpResponse<String> badUrlResp = post("/api/workspace/projects/" + projectId + "/outcomes", owner, badUrl);
        assertThat(badUrlResp.statusCode()).isEqualTo(400);
        assertThat(json(badUrlResp).get("error").asText()).isEqualTo("INVALID_URL");

        Map<String, Object> badType = outcomePayload("\u975e\u6cd5\u7c7b\u578b");
        badType.put("type", "podcast");
        HttpResponse<String> badTypeResp = post("/api/workspace/projects/" + projectId + "/outcomes", owner, badType);
        assertThat(badTypeResp.statusCode()).isEqualTo(400);
        assertThat(json(badTypeResp).get("error").asText()).isEqualTo("INVALID_OUTCOME_TYPE");

        // 无效裁决与不存在的成果。
        long outcomeId = submitOutcome(owner, projectId, outcomePayload("\u6b63\u5e38\u6210\u679c"));
        HttpResponse<String> badDecision = post(
            "/api/admin/outcomes/reviews/" + outcomeId + "/decision",
            admin,
            Map.of("decision", "maybe")
        );
        assertThat(badDecision.statusCode()).isEqualTo(400);
        assertThat(json(badDecision).get("error").asText()).isEqualTo("INVALID_DECISION");
        assertThat(get("/api/admin/outcomes/reviews/999999", admin).statusCode()).isEqualTo(404);
    }

    @Test
    void reviewNoteAcceptsFiveHundredCharactersAndRejectsLongerInput() throws Exception {
        createUser("owner@sjtu.edu.cn", "负责人", Role.STUDENT);
        createUser("admin@sjtu.edu.cn", "审核员", Role.ADMIN);
        String owner = loginCookie("owner@sjtu.edu.cn");
        String admin = loginCookie("admin@sjtu.edu.cn");
        long projectId = createProject(owner, projectPayload());
        submitAndApprove(owner, admin, projectId);

        long acceptedId = submitOutcome(owner, projectId, outcomePayload("五百字审核意见"));
        HttpResponse<String> accepted = post(
            "/api/admin/outcomes/reviews/" + acceptedId + "/decision",
            admin,
            Map.of("decision", "rejected", "note", "评".repeat(500))
        );
        assertThat(accepted.statusCode()).isEqualTo(200);
        assertThat(json(accepted).get("reviewNote").asText()).hasSize(500);

        long rejectedId = submitOutcome(owner, projectId, outcomePayload("超长审核意见"));
        HttpResponse<String> rejected = post(
            "/api/admin/outcomes/reviews/" + rejectedId + "/decision",
            admin,
            Map.of("decision", "rejected", "note", "评".repeat(501))
        );
        assertThat(rejected.statusCode()).isEqualTo(400);
        assertThat(outcomes.findById(rejectedId).orElseThrow().getReviewStatus().apiValue())
            .isEqualTo("pending");
    }

    @Test
    void reviewRecordsAndStatsMergeProjectsAndOutcomes() throws Exception {
        createUser("owner@sjtu.edu.cn", "\u8d1f\u8d23\u4eba", Role.STUDENT);
        createUser("admin@sjtu.edu.cn", "\u5ba1\u6838\u5458", Role.ADMIN);
        String owner = loginCookie("owner@sjtu.edu.cn");
        String admin = loginCookie("admin@sjtu.edu.cn");

        long projectId = createProject(owner, projectPayload());
        submitAndApprove(owner, admin, projectId);

        long approvedOutcome = submitOutcome(owner, projectId, outcomePayload("\u901a\u8fc7\u6210\u679c"));
        approveOutcome(admin, approvedOutcome);
        long rejectedOutcome = submitOutcome(owner, projectId, outcomePayload("\u9a73\u56de\u6210\u679c"));
        assertThat(post(
            "/api/admin/outcomes/reviews/" + rejectedOutcome + "/decision",
            admin,
            Map.of("decision", "rejected", "note", "\u5185\u5bb9\u4e0d\u7b26")
        ).statusCode()).isEqualTo(200);
        long pendingOutcome = submitOutcome(owner, projectId, outcomePayload("\u5f85\u5ba1\u6210\u679c"));
        assertThat(pendingOutcome).isPositive();

        // 已审记录 = 1 项目 + 2 成果，待审的不计入。
        JsonNode records = json(get("/api/admin/reviews/records", admin));
        assertThat(records).hasSize(3);
        List<String> ids = bodyList(get("/api/admin/reviews/records", admin)).stream()
            .map(n -> n.get("id").asText())
            .toList();
        assertThat(ids).contains("p-" + projectId, "o-" + approvedOutcome, "o-" + rejectedOutcome);
        for (JsonNode record : records) {
            assertThat(record.get("reviewer").asText()).isEqualTo("\u5ba1\u6838\u5458");
            assertThat(record.get("at").asText()).isNotBlank();
        }

        JsonNode stats = json(get("/api/admin/projects/review-stats", admin));
        assertThat(stats.get("pendingProjects").asLong()).isEqualTo(0);
        assertThat(stats.get("pendingOutcomes").asLong()).isEqualTo(1);
        assertThat(stats.get("reviewedTotal").asLong()).isEqualTo(3);

        assertThat(json(get("/api/workspace/projects/stats", owner)).get("pendingOutcomes").asLong()).isEqualTo(1);
    }

    private Map<String, Object> outcomePayload(String title) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("title", title);
        payload.put("type", "image");
        payload.put("url", "/img/record.jpg");
        payload.put("cover", "/img/record-cover.jpg");
        payload.put("description", "\u5b9e\u8df5\u8fc7\u7a0b\u5f71\u50cf\u8bb0\u5f55\u3002");
        return payload;
    }

    private long submitOutcome(String cookie, long projectId, Map<String, Object> payload) throws Exception {
        HttpResponse<String> response = post("/api/workspace/projects/" + projectId + "/outcomes", cookie, payload);
        assertThat(response.statusCode()).isEqualTo(200);
        return json(response).get("id").asLong();
    }

    private void approveOutcome(String admin, long outcomeId) throws Exception {
        HttpResponse<String> decision = post(
            "/api/admin/outcomes/reviews/" + outcomeId + "/decision",
            admin,
            Map.of("decision", "approved")
        );
        assertThat(decision.statusCode()).isEqualTo(200);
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

    private void submitAndApprove(String owner, String admin, long id) throws Exception {
        post("/api/workspace/projects/" + id + "/submit", owner, null);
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
