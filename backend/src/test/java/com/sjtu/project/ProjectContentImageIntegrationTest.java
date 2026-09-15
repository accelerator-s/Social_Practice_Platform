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
import com.sjtu.superadmin.domain.AuditLog;
import com.sjtu.superadmin.repository.AuditLogRepository;
import com.sjtu.superadmin.service.UploadAnomalyRecorder;
import com.sjtu.user.domain.Role;
import com.sjtu.user.domain.User;
import com.sjtu.user.domain.UserStatus;
import com.sjtu.user.repository.UserRepository;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

// 正文插图上传：安全管线（魔数/重编码/随机名）、归属校验与被拒审计。
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class ProjectContentImageIntegrationTest {

    private static final String PASSWORD = "123456";
    private static final String CONTENT_PREFIX = "/uploads/project-content/";

    @TempDir
    static Path uploadDir;

    @DynamicPropertySource
    static void uploadProperties(DynamicPropertyRegistry registry) {
        registry.add("app.upload.dir", () -> uploadDir.toString());
    }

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
    ProjectMembershipRepository memberships;

    @Autowired
    ProjectRepository projects;

    @Autowired
    UserRepository users;

    @Autowired
    AuthSessionRepository sessions;

    @Autowired
    AuditLogRepository auditLogs;

    @Autowired
    PasswordEncoder passwordEncoder;

    @BeforeEach
    void cleanDatabase() {
        auditLogs.deleteAll();
        registrations.deleteAll();
        activities.deleteAll();
        outcomes.deleteAll();
        memberships.deleteAll();
        projects.deleteAll();
        sessions.deleteAll();
        users.deleteAll();
    }

    @Test
    void contentImageUploadReencodesToPublicJpeg() throws Exception {
        createUser("student@sjtu.edu.cn", "学生", Role.STUDENT);
        String student = loginCookie("student@sjtu.edu.cn");
        long id = createProject(student);

        HttpResponse<String> uploaded = uploadContentImage(
            id, student, pngBytes(2048, 1280), "../../shot.png", "image/png");
        assertThat(uploaded.statusCode()).isEqualTo(200);
        String url = json(uploaded).get("url").asText();
        assertThat(url).startsWith(CONTENT_PREFIX).endsWith(".jpg");
        assertThat(url).doesNotContain("shot.png", "..", "\\");

        Path stored = uploadDir.resolve("project-content").resolve(url.substring(CONTENT_PREFIX.length()));
        assertThat(Files.exists(stored)).isTrue();

        // 匿名可读，且落盘的是限尺寸重编码后的 JPEG。
        HttpResponse<byte[]> served = getBytes(url, null);
        assertThat(served.statusCode()).isEqualTo(200);
        assertThat(served.headers().firstValue(HttpHeaders.CONTENT_TYPE).orElse(""))
            .contains("image/jpeg");
        assertThat(served.headers().firstValue("X-Content-Type-Options").orElse(""))
            .isEqualToIgnoringCase("nosniff");
        BufferedImage image = ImageIO.read(new ByteArrayInputStream(served.body()));
        assertThat(image).isNotNull();
        assertThat(image.getWidth()).isLessThanOrEqualTo(1600);
        assertThat(image.getHeight()).isLessThanOrEqualTo(1600);
    }

    @Test
    void uploadedImageRemainsAHomepageCandidateWithoutMarkdownReference() throws Exception {
        createUser("student@sjtu.edu.cn", "学生", Role.STUDENT);
        createUser("admin@sjtu.edu.cn", "审核员", Role.ADMIN);
        String student = loginCookie("student@sjtu.edu.cn");
        String admin = loginCookie("admin@sjtu.edu.cn");
        long id = createProject(student);

        HttpResponse<String> uploaded = uploadContentImage(
            id, student, pngBytes(320, 200), "field-work.png", "image/png");
        assertThat(uploaded.statusCode()).isEqualTo(200);
        String url = json(uploaded).get("url").asText();

        assertThat(post("/api/workspace/projects/" + id + "/submit", student, null).statusCode())
            .isEqualTo(200);
        assertThat(post(
            "/api/admin/projects/reviews/" + id + "/decision",
            admin,
            Map.of("decision", "approved")
        ).statusCode()).isEqualTo(200);

        JsonNode images = json(get("/api/admin/projects/published", admin)).get(0).get("images");
        assertThat(images).hasSize(1);
        assertThat(images.get(0).get("id").asText()).startsWith("upload-");
        assertThat(images.get(0).get("label").asText()).isEqualTo("field-work.png");
        assertThat(images.get(0).get("src").asText()).isEqualTo(url);
    }

    @Test
    void forgedImageIsRejectedAndAudited() throws Exception {
        createUser("student@sjtu.edu.cn", "学生", Role.STUDENT);
        String student = loginCookie("student@sjtu.edu.cn");
        long id = createProject(student);

        byte[] disguised = "<?php echo 1; ?>".getBytes(StandardCharsets.UTF_8);
        HttpResponse<String> rejected = uploadContentImage(id, student, disguised, "a.png", "image/png");
        assertThat(rejected.statusCode()).isEqualTo(400);
        assertThat(json(rejected).get("error").asText()).isEqualTo("INVALID_CONTENT_IMAGE");

        List<AuditLog> logs = auditLogs.findAll().stream()
            .filter(log -> UploadAnomalyRecorder.ACTION.equals(log.getAction()))
            .toList();
        assertThat(logs).hasSize(1);
        assertThat(logs.get(0).getTargetType()).isEqualTo("upload");
        assertThat(logs.get(0).getTargetId()).isEqualTo("content-image");
        assertThat(logs.get(0).getDetail()).isEqualTo("INVALID_CONTENT_IMAGE");
        assertThat(logs.get(0).getActorName()).isEqualTo("学生");
    }

    @Test
    void foreignOwnerAndAnonymousCannotUpload() throws Exception {
        createUser("student@sjtu.edu.cn", "学生", Role.STUDENT);
        createUser("other@sjtu.edu.cn", "其他学生", Role.STUDENT);
        String student = loginCookie("student@sjtu.edu.cn");
        String other = loginCookie("other@sjtu.edu.cn");
        long id = createProject(student);

        HttpResponse<String> foreign = uploadContentImage(id, other, pngBytes(32, 32), "a.png", "image/png");
        assertThat(foreign.statusCode()).isEqualTo(404);
        assertThat(json(foreign).get("error").asText()).isEqualTo("PROJECT_NOT_FOUND");

        HttpResponse<String> anonymous = uploadContentImage(id, null, pngBytes(32, 32), "a.png", "image/png");
        assertThat(anonymous.statusCode()).isEqualTo(401);

        // 越权与未登录不属于上传内容异常，不落 upload.rejected。
        assertThat(auditLogs.findAll().stream()
            .filter(log -> UploadAnomalyRecorder.ACTION.equals(log.getAction()))).isEmpty();
    }

    private long createProject(String cookie) throws Exception {
        HttpResponse<String> response = post("/api/workspace/projects", cookie, Map.of(
            "name", "满满项目",
            "summary", "走进革命圣地开展红色教育实践。",
            "locations", List.of(Map.of(
                "province", "陕西省",
                "centroid", List.of(109.49, 36.59)
            )),
            "category", 0,
            "content", "## 宝塔山",
            "outcomesPlan", List.of("实践报告一份"),
            "schedule", List.of(Map.of(
                "phase", "前期调研",
                "date", "2026-08-01",
                "endDate", "2026-08-01",
                "locations", List.of(0)
            ))
        ));
        assertThat(response.statusCode()).isEqualTo(200);
        return json(response).get("id").asLong();
    }

    private HttpResponse<String> uploadContentImage(
        long projectId,
        String cookie,
        byte[] fileBytes,
        String filename,
        String contentType
    ) throws Exception {
        String boundary = "----content-image-" + System.nanoTime();
        ByteArrayOutputStream body = new ByteArrayOutputStream();
        body.write((
            "--" + boundary + "\r\n"
            + "Content-Disposition: form-data; name=\"image\"; filename=\"" + filename + "\"\r\n"
            + "Content-Type: " + contentType + "\r\n\r\n"
        ).getBytes(StandardCharsets.UTF_8));
        body.write(fileBytes);
        body.write(("\r\n--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8));

        HttpRequest.Builder builder = request("/api/workspace/projects/" + projectId + "/content-images")
            .header(HttpHeaders.CONTENT_TYPE, "multipart/form-data; boundary=" + boundary)
            .POST(HttpRequest.BodyPublishers.ofByteArray(body.toByteArray()));
        if (cookie != null) builder.header(HttpHeaders.COOKIE, cookie);
        return client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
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

    private HttpResponse<String> post(String path, String cookie, Object payload) throws Exception {
        HttpRequest.Builder builder = request(path)
            .header(HttpHeaders.CONTENT_TYPE, "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(payload)));
        if (cookie != null) builder.header(HttpHeaders.COOKIE, cookie);
        return client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> get(String path, String cookie) throws Exception {
        HttpRequest.Builder builder = request(path).GET();
        if (cookie != null) builder.header(HttpHeaders.COOKIE, cookie);
        return client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<byte[]> getBytes(String path, String cookie) throws Exception {
        HttpRequest.Builder builder = request(path).GET();
        if (cookie != null) builder.header(HttpHeaders.COOKIE, cookie);
        return client.send(builder.build(), HttpResponse.BodyHandlers.ofByteArray());
    }

    private byte[] pngBytes(int width, int height) throws Exception {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        ImageIO.write(image, "png", output);
        return output.toByteArray();
    }

    private HttpRequest.Builder request(String path) {
        return HttpRequest.newBuilder(URI.create("http://localhost:" + port + path));
    }

    private JsonNode json(HttpResponse<String> response) throws Exception {
        return objectMapper.readTree(response.body());
    }
}
