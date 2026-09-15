package com.sjtu.account;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sjtu.auth.repository.AuthSessionRepository;
import com.sjtu.support.security.SecurityRateLimitRepository;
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

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class AccountProfileIntegrationTest {

    private static final String PASSWORD = "123456";
    private static final String AVATAR_PREFIX = "/uploads/avatars/";

    // 上传目录指向 JUnit 临时目录，测试结束自动清理，不在仓库留残留。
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
    UserRepository users;

    @Autowired
    AuthSessionRepository sessions;

    @Autowired
    PasswordEncoder passwordEncoder;

    @Autowired
    SecurityRateLimitRepository rateLimits;

    @BeforeEach
    void cleanDatabase() {
        rateLimits.deleteAll();
        sessions.deleteAll();
        users.deleteAll();
    }

    @Test
    void profileUpdateRoundTripsThroughMe() throws Exception {
        createUser("student@sjtu.edu.cn");
        String cookie = loginCookie("student@sjtu.edu.cn");

        HttpResponse<String> updated = putJson("/api/account/profile", cookie, Map.of(
            "phone", " 13800001111 ",
            "college", "软件学院",
            "grade", "大三",
            "bio", "热爱实践。"
        ));
        assertThat(updated.statusCode()).isEqualTo(200);
        JsonNode body = json(updated);
        assertThat(body.get("phone").asText()).isEqualTo("13800001111");
        assertThat(body.get("college").asText()).isEqualTo("软件学院");
        assertThat(body.get("grade").asText()).isEqualTo("大三");
        assertThat(body.get("bio").asText()).isEqualTo("热爱实践。");

        JsonNode me = json(get("/api/account/me", cookie));
        assertThat(me.get("phone").asText()).isEqualTo("13800001111");
        assertThat(me.get("college").asText()).isEqualTo("软件学院");

        // 空串归 null。
        HttpResponse<String> cleared = putJson("/api/account/profile", cookie, Map.of("phone", "  "));
        assertThat(json(cleared).get("phone").isNull()).isTrue();
    }

    @Test
    void nameCanBeUpdatedViaFieldEndpointAndRejectsBlank() throws Exception {
        createUser("student@sjtu.edu.cn");
        String cookie = loginCookie("student@sjtu.edu.cn");

        HttpResponse<String> updated = patchJson("/api/account/profile/name", cookie, Map.of("value", " 张三 "));
        assertThat(updated.statusCode()).isEqualTo(200);
        assertThat(json(updated).get("name").asText()).isEqualTo("张三");
        assertThat(json(get("/api/account/me", cookie)).get("name").asText()).isEqualTo("张三");

        HttpResponse<String> blank = patchJson("/api/account/profile/name", cookie, Map.of("value", "  "));
        assertThat(blank.statusCode()).isEqualTo(400);
        assertThat(json(blank).get("error").asText()).isEqualTo("NAME_REQUIRED");

        HttpResponse<String> tooLong = patchJson("/api/account/profile/name", cookie, Map.of("value", "名".repeat(81)));
        assertThat(tooLong.statusCode()).isEqualTo(400);
        assertThat(json(tooLong).get("error").asText()).isEqualTo("INVALID_PROFILE");
        assertThat(json(get("/api/account/me", cookie)).get("name").asText()).isEqualTo("张三");

        assertThat(patchJson("/api/account/profile/name", null, Map.of("value", "匿名")).statusCode()).isEqualTo(401);
    }

    @Test
    void profileRejectsOverlongFieldsAndAnonymous() throws Exception {
        createUser("student@sjtu.edu.cn");
        String cookie = loginCookie("student@sjtu.edu.cn");

        HttpResponse<String> tooLong = putJson("/api/account/profile", cookie, Map.of("phone", "1".repeat(33)));
        assertThat(tooLong.statusCode()).isEqualTo(400);
        assertThat(json(tooLong).get("error").asText()).isEqualTo("INVALID_PROFILE");

        assertThat(putJson("/api/account/profile", null, Map.of("phone", "138")).statusCode()).isEqualTo(401);
        assertThat(uploadAvatar(null, pngBytes(10, 10), "a.png", "image/png").statusCode()).isEqualTo(401);
    }

    @Test
    void avatarUploadServesReencodedPngPublicly() throws Exception {
        createUser("student@sjtu.edu.cn");
        String cookie = loginCookie("student@sjtu.edu.cn");

        HttpResponse<String> uploaded = uploadAvatar(cookie, pngBytes(64, 64), "me.png", "image/png");
        assertThat(uploaded.statusCode()).isEqualTo(200);
        String avatarUrl = json(uploaded).get("avatarUrl").asText();
        assertThat(avatarUrl).startsWith(AVATAR_PREFIX).endsWith(".png");

        // 头像匿名可读，且只以 image/png 返回。
        HttpResponse<byte[]> served = getBytes(avatarUrl, null);
        assertThat(served.statusCode()).isEqualTo(200);
        assertThat(served.headers().firstValue(HttpHeaders.CONTENT_TYPE).orElse("")).contains("image/png");
        assertThat(ImageIO.read(new ByteArrayInputStream(served.body()))).isNotNull();

        JsonNode me = json(get("/api/account/me", cookie));
        assertThat(me.get("avatarUrl").asText()).isEqualTo(avatarUrl);
    }

    @Test
    void avatarRejectsNonImagePayloads() throws Exception {
        createUser("student@sjtu.edu.cn");
        String cookie = loginCookie("student@sjtu.edu.cn");

        // 文本改名 + 伪装 Content-Type：魔数校验拦下。
        byte[] text = "hello, not an image".getBytes(StandardCharsets.UTF_8);
        HttpResponse<String> disguised = uploadAvatar(cookie, text, "cute.png", "image/png");
        assertThat(disguised.statusCode()).isEqualTo(400);
        assertThat(json(disguised).get("error").asText()).isEqualTo("INVALID_AVATAR");

        // 文件包含 PNG 魔数但内容非法，完整解码时应拒绝。
        byte[] polyglot = new byte[256];
        polyglot[0] = (byte) 0x89;
        polyglot[1] = 'P';
        polyglot[2] = 'N';
        polyglot[3] = 'G';
        HttpResponse<String> fake = uploadAvatar(cookie, polyglot, "fake.png", "image/png");
        assertThat(fake.statusCode()).isEqualTo(400);
        assertThat(json(fake).get("error").asText()).isEqualTo("INVALID_AVATAR");

        // 单边超过 4096 的超尺寸图：只读头部即拒绝。
        HttpResponse<String> huge = uploadAvatar(cookie, pngBytes(4097, 10), "wide.png", "image/png");
        assertThat(huge.statusCode()).isEqualTo(400);
        assertThat(json(huge).get("error").asText()).isEqualTo("INVALID_AVATAR");

        // 超过 2MB 由 multipart 上限拦截。
        HttpResponse<String> tooBig = uploadAvatar(cookie, new byte[2_500_000], "big.png", "image/png");
        assertThat(tooBig.statusCode()).isEqualTo(400);
        assertThat(json(tooBig).get("error").asText()).isEqualTo("AVATAR_TOO_LARGE");
    }

    @Test
    void avatarIsDownscaledAndOldFileRemovedOnReplace() throws Exception {
        createUser("student@sjtu.edu.cn");
        String cookie = loginCookie("student@sjtu.edu.cn");

        HttpResponse<String> first = uploadAvatar(cookie, pngBytes(1024, 768), "big.png", "image/png");
        assertThat(first.statusCode()).isEqualTo(200);
        String firstUrl = json(first).get("avatarUrl").asText();

        // 落盘文件已等比缩放到 512 以内，且为服务端重编码的 PNG。
        BufferedImage stored = ImageIO.read(avatarFile(firstUrl).toFile());
        assertThat(stored).isNotNull();
        assertThat(stored.getWidth()).isEqualTo(512);
        assertThat(stored.getHeight()).isEqualTo(384);

        HttpResponse<String> second = uploadAvatar(cookie, pngBytes(32, 32), "new.png", "image/png");
        assertThat(second.statusCode()).isEqualTo(200);
        String secondUrl = json(second).get("avatarUrl").asText();
        assertThat(secondUrl).isNotEqualTo(firstUrl);
        assertThat(Files.exists(avatarFile(firstUrl))).isFalse();
        assertThat(Files.exists(avatarFile(secondUrl))).isTrue();

        HttpResponse<String> removed = deleteRequest("/api/account/avatar", cookie);
        assertThat(removed.statusCode()).isEqualTo(200);
        assertThat(json(removed).get("avatarUrl").isNull()).isTrue();
        assertThat(Files.exists(avatarFile(secondUrl))).isFalse();
        assertThat(json(get("/api/account/me", cookie)).get("avatarUrl").isNull()).isTrue();
    }

    @Test
    void avatarUploadIsRateLimitedPerUser() throws Exception {
        createUser("student@sjtu.edu.cn");
        String cookie = loginCookie("student@sjtu.edu.cn");
        byte[] image = pngBytes(8, 8);

        for (int i = 0; i < 10; i++) {
            assertThat(uploadAvatar(cookie, image, "avatar.png", "image/png").statusCode()).isEqualTo(200);
        }
        HttpResponse<String> limited = uploadAvatar(cookie, image, "avatar.png", "image/png");
        assertThat(limited.statusCode()).isEqualTo(429);
        assertThat(json(limited).get("error").asText()).isEqualTo("AVATAR_RATE_LIMITED");
    }

    @Test
    void profileSetupRequiresLoginAndAllBasicFieldsButNotBio() throws Exception {
        createUser("student@sjtu.edu.cn");
        Map<String, String> profile = Map.of(
            "name", "张三",
            "studentId", "523030910001",
            "phone", "13800000000",
            "college", "软件学院",
            "grade", "大三",
            "bio", ""
        );

        assertThat(completeSetup(null, profile).statusCode()).isEqualTo(401);

        String cookie = loginCookie("student@sjtu.edu.cn");
        HttpResponse<String> completed = completeSetup(cookie, profile);
        assertThat(completed.statusCode()).isEqualTo(200);
        JsonNode body = json(completed);
        assertThat(body.get("name").asText()).isEqualTo("张三");
        assertThat(body.get("studentId").asText()).isEqualTo("523030910001");
        assertThat(body.get("phone").asText()).isEqualTo("13800000000");
        assertThat(body.get("college").asText()).isEqualTo("软件学院");
        assertThat(body.get("grade").asText()).isEqualTo("大三");
        assertThat(body.get("bio").isNull()).isTrue();

        Map<String, String> updated = Map.of(
            "name", "李四",
            "studentId", "523030910001",
            "phone", "13900000000",
            "college", "软件学院",
            "grade", "大四",
            "bio", ""
        );
        assertThat(completeSetup(cookie, updated).statusCode()).isEqualTo(200);
        assertThat(json(get("/api/account/me", cookie)).get("name").asText()).isEqualTo("李四");
    }

    @Test
    void profileSetupRejectsEachMissingBasicField() throws Exception {
        createUser("student@sjtu.edu.cn");
        String cookie = loginCookie("student@sjtu.edu.cn");
        Map<String, String> valid = Map.of(
            "name", "张三",
            "studentId", "523030910001",
            "phone", "13800000000",
            "college", "软件学院",
            "grade", "大三"
        );

        for (Map.Entry<String, String> required : Map.of(
            "name", "NAME_REQUIRED",
            "studentId", "STUDENT_ID_REQUIRED",
            "phone", "PHONE_REQUIRED",
            "college", "COLLEGE_REQUIRED",
            "grade", "GRADE_REQUIRED"
        ).entrySet()) {
            java.util.HashMap<String, String> profile = new java.util.HashMap<>(valid);
            profile.put(required.getKey(), " ");
            HttpResponse<String> response = completeSetup(cookie, profile);
            assertThat(response.statusCode()).isEqualTo(400);
            assertThat(json(response).get("error").asText()).isEqualTo(required.getValue());
        }
    }

    @Test
    void personalFieldsAreHiddenFromAdminManagementView() throws Exception {
        // 学生填写资料后被任命为管理员，超管的任免视图不得带出手机号等个人字段。
        createUser("student@sjtu.edu.cn");
        String studentCookie = loginCookie("student@sjtu.edu.cn");
        assertThat(putJson("/api/account/profile", studentCookie, Map.of(
            "phone", "13911112222",
            "college", "电院",
            "grade", "大二",
            "bio", "隐私简介"
        )).statusCode()).isEqualTo(200);

        createUser("root@sjtu.edu.cn", Role.SUPERADMIN);
        String rootCookie = loginCookie("root@sjtu.edu.cn");
        Long studentId = users.findByEmailIgnoreCase("student@sjtu.edu.cn").orElseThrow().getId();
        HttpResponse<String> promoted = postJson("/api/superadmin/admins", rootCookie, Map.of("userId", studentId));
        assertThat(promoted.statusCode()).isEqualTo(200);

        for (JsonNode node : new JsonNode[] {json(promoted), json(get("/api/superadmin/admins", rootCookie)).get(0)}) {
            assertThat(node.get("email").asText()).isEqualTo("student@sjtu.edu.cn");
            assertThat(node.has("phone")).isFalse();
            assertThat(node.has("college")).isFalse();
            assertThat(node.has("grade")).isFalse();
            assertThat(node.has("bio")).isFalse();
            assertThat(node.has("avatarUrl")).isFalse();
        }
    }

    private Path avatarFile(String avatarUrl) {
        return uploadDir.resolve("avatars").resolve(avatarUrl.substring(AVATAR_PREFIX.length()));
    }

    private byte[] pngBytes(int width, int height) throws Exception {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(image, "png", out);
        return out.toByteArray();
    }

    private HttpResponse<String> uploadAvatar(
        String cookie,
        byte[] fileBytes,
        String filename,
        String contentType
    ) throws Exception {
        String boundary = "----avatar" + System.nanoTime();
        ByteArrayOutputStream body = new ByteArrayOutputStream();
        body.write((
            "--" + boundary + "\r\n"
            + "Content-Disposition: form-data; name=\"file\"; filename=\"" + filename + "\"\r\n"
            + "Content-Type: " + contentType + "\r\n\r\n"
        ).getBytes(StandardCharsets.UTF_8));
        body.write(fileBytes);
        body.write(("\r\n--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8));

        HttpRequest.Builder builder = request("/api/account/avatar")
            .header(HttpHeaders.CONTENT_TYPE, "multipart/form-data; boundary=" + boundary)
            .POST(HttpRequest.BodyPublishers.ofByteArray(body.toByteArray()));
        if (cookie != null) builder.header(HttpHeaders.COOKIE, cookie);
        return client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> completeSetup(String cookie, Object profile) throws Exception {
        String boundary = "----profile" + System.nanoTime();
        ByteArrayOutputStream body = new ByteArrayOutputStream();
        body.write((
            "--" + boundary + "\r\n"
            + "Content-Disposition: form-data; name=\"profile\"\r\n"
            + "Content-Type: application/json\r\n\r\n"
            + objectMapper.writeValueAsString(profile)
            + "\r\n--" + boundary + "--\r\n"
        ).getBytes(StandardCharsets.UTF_8));

        HttpRequest.Builder builder = request("/api/account/setup")
            .header(HttpHeaders.CONTENT_TYPE, "multipart/form-data; boundary=" + boundary)
            .POST(HttpRequest.BodyPublishers.ofByteArray(body.toByteArray()));
        if (cookie != null) builder.header(HttpHeaders.COOKIE, cookie);
        return client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    private User createUser(String email) {
        return createUser(email, Role.STUDENT);
    }

    private User createUser(String email, Role role) {
        User user = new User();
        user.setName("同学");
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(PASSWORD));
        user.setRole(role);
        user.setStatus(UserStatus.ACTIVE);
        user.setEmailVerified(true);
        return users.save(user);
    }

    private String loginCookie(String email) throws Exception {
        HttpResponse<String> response = postJson("/api/auth/login", null, Map.of("account", email, "password", PASSWORD));
        assertThat(response.statusCode()).isEqualTo(200);
        String setCookie = response.headers().firstValue(HttpHeaders.SET_COOKIE).orElseThrow();
        return setCookie.split(";", 2)[0];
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

    private HttpResponse<String> postJson(String path, String cookie, Object payload) throws Exception {
        HttpRequest.Builder builder = request(path)
            .header(HttpHeaders.CONTENT_TYPE, "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(payload)));
        if (cookie != null) builder.header(HttpHeaders.COOKIE, cookie);
        return client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> putJson(String path, String cookie, Object payload) throws Exception {
        HttpRequest.Builder builder = request(path)
            .header(HttpHeaders.CONTENT_TYPE, "application/json")
            .PUT(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(payload)));
        if (cookie != null) builder.header(HttpHeaders.COOKIE, cookie);
        return client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> patchJson(String path, String cookie, Object payload) throws Exception {
        HttpRequest.Builder builder = request(path)
            .header(HttpHeaders.CONTENT_TYPE, "application/json")
            .method("PATCH", HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(payload)));
        if (cookie != null) builder.header(HttpHeaders.COOKIE, cookie);
        return client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> deleteRequest(String path, String cookie) throws Exception {
        HttpRequest.Builder builder = request(path).DELETE();
        if (cookie != null) builder.header(HttpHeaders.COOKIE, cookie);
        return client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpRequest.Builder request(String path) {
        return HttpRequest.newBuilder(URI.create("http://localhost:" + port + path));
    }

    private JsonNode json(HttpResponse<String> response) throws Exception {
        return objectMapper.readTree(response.body());
    }
}
