package com.sjtu.auth;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.sjtu.user.domain.Role;
import com.sjtu.user.domain.User;
import com.sjtu.user.domain.UserStatus;
import java.net.http.HttpResponse;
import java.util.Map;
import org.junit.jupiter.api.Test;

// 路径门禁、角色边界、超管任免与用户治理、通知可见性。
class AuthAccessControlIntegrationTest extends AuthIntegrationTestSupport {

    @Test
    void adminPathRequiresLogin() throws Exception {
        HttpResponse<String> response = get("/api/admin/anything", null);

        assertThat(response.statusCode()).isEqualTo(401);
        assertThat(json(response).get("error").asText()).isEqualTo("UNAUTHORIZED");
    }

    @Test
    void unmatchedApiPathRequiresLogin() throws Exception {
        HttpResponse<String> response = get("/api/workspace/projects", null);

        assertThat(response.statusCode()).isEqualTo(401);
        assertThat(json(response).get("error").asText()).isEqualTo("UNAUTHORIZED");
    }

    @Test
    void contentApiRequiresLoginOutsidePublicMap() throws Exception {
        HttpResponse<String> response = get("/api/locations", null);

        assertThat(response.statusCode()).isEqualTo(401);
        assertThat(json(response).get("error").asText()).isEqualTo("UNAUTHORIZED");
    }

    @Test
    void publicMapApiDoesNotRequireLogin() throws Exception {
        HttpResponse<String> response = get("/api/public/map/locations", null);

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(json(response)).isEmpty();
    }

    @Test
    void studentCannotAccessAdminPath() throws Exception {
        createUser("student@sjtu.edu.cn", null, Role.STUDENT, UserStatus.ACTIVE, true);
        String cookie = loginCookie("student@sjtu.edu.cn");

        HttpResponse<String> response = get("/api/admin/anything", cookie);

        assertThat(response.statusCode()).isEqualTo(403);
        assertThat(json(response).get("error").asText()).isEqualTo("FORBIDDEN");
    }

    @Test
    void adminCannotAccessSuperadminAdminManagement() throws Exception {
        createUser("admin@sjtu.edu.cn", null, Role.ADMIN, UserStatus.ACTIVE, true);
        String cookie = loginCookie("admin@sjtu.edu.cn");

        HttpResponse<String> response = get("/api/superadmin/admins", cookie);

        assertThat(response.statusCode()).isEqualTo(403);
        assertThat(json(response).get("error").asText()).isEqualTo("FORBIDDEN");
    }

    @Test
    void existingSessionsFollowRoleAndStatusChanges() throws Exception {
        createUser("root@sjtu.edu.cn", null, Role.SUPERADMIN, UserStatus.ACTIVE, true);
        User user = createUser("member@sjtu.edu.cn", null, Role.STUDENT, UserStatus.ACTIVE, true);
        String root = loginCookie("root@sjtu.edu.cn");
        String first = loginCookie(user.getEmail());
        String second = loginCookie(user.getEmail());
        String reviews = "/api/admin/projects/review-stats";
        assertThat(get(reviews, first).statusCode()).isEqualTo(403);
        assertThat(postJson("/api/superadmin/admins", root, Map.of("userId", user.getId())).statusCode()).isEqualTo(200);
        assertThat(get(reviews, first).statusCode()).isEqualTo(200);
        assertThat(get("/api/superadmin/users", first).statusCode()).isEqualTo(403);
        assertThat(delete("/api/superadmin/admins/" + user.getId(), root).statusCode()).isEqualTo(200);
        assertThat(get(reviews, second).statusCode()).isEqualTo(403);
        String path = "/api/superadmin/users/" + user.getId() + "/status";
        assertThat(putJson(path, root, Map.of("status", "disabled", "reason", "违反平台使用规定")).statusCode())
            .isEqualTo(200);
        assertThat(login(user.getEmail(), LOGIN_PASSWORD).statusCode()).isEqualTo(403);
        for (String cookie : java.util.List.of(first, second)) {
            assertThat(get("/api/account/me", cookie).statusCode()).isEqualTo(401);
            assertThat(postJson("/api/workspace/projects/submit", cookie, Map.of()).statusCode()).isEqualTo(401);
        }
        assertThat(putJson(path, root, Map.of("status", "active")).statusCode()).isEqualTo(200);
        assertThat(get("/api/account/me", first).statusCode()).isEqualTo(401);
        assertThat(get("/api/account/me", second).statusCode()).isEqualTo(401);
    }

    @Test
    void superadminCanListAdmins() throws Exception {
        createUser("root@sjtu.edu.cn", null, Role.SUPERADMIN, UserStatus.ACTIVE, true);
        createUser("admin@sjtu.edu.cn", null, Role.ADMIN, UserStatus.ACTIVE, true);
        createUser("student@sjtu.edu.cn", null, Role.STUDENT, UserStatus.ACTIVE, true);
        String cookie = loginCookie("root@sjtu.edu.cn");

        HttpResponse<String> response = get("/api/superadmin/admins", cookie);
        JsonNode body = json(response);

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(body).hasSize(1);
        assertThat(body.get(0).get("email").asText()).isEqualTo("admin@sjtu.edu.cn");
        assertThat(body.get(0).get("role").asText()).isEqualTo("admin");
    }

    @Test
    void superadminCanPromoteVerifiedActiveUserToAdmin() throws Exception {
        createUser("root@sjtu.edu.cn", null, Role.SUPERADMIN, UserStatus.ACTIVE, true);
        User student = createUser("student@sjtu.edu.cn", null, Role.STUDENT, UserStatus.ACTIVE, true);
        String cookie = loginCookie("root@sjtu.edu.cn");

        HttpResponse<String> response = postJson("/api/superadmin/admins", cookie, Map.of("userId", student.getId()));
        JsonNode body = json(response);

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(body.get("role").asText()).isEqualTo("admin");
        assertThat(body.get("permissions").toString()).contains("admin:access");
        assertThat(users.findById(student.getId()).orElseThrow().getRole()).isEqualTo(Role.ADMIN);
    }

    @Test
    void superadminCannotPromoteUnverifiedUser() throws Exception {
        createUser("root@sjtu.edu.cn", null, Role.SUPERADMIN, UserStatus.ACTIVE, true);
        User student = createUser("student@sjtu.edu.cn", null, Role.STUDENT, UserStatus.ACTIVE, false);
        String cookie = loginCookie("root@sjtu.edu.cn");

        HttpResponse<String> response = postJson("/api/superadmin/admins", cookie, Map.of("userId", student.getId()));

        assertThat(response.statusCode()).isEqualTo(400);
        assertThat(json(response).get("error").asText()).isEqualTo("EMAIL_NOT_VERIFIED");
        assertThat(users.findById(student.getId()).orElseThrow().getRole()).isEqualTo(Role.STUDENT);
    }

    @Test
    void superadminCannotPromoteDisabledUser() throws Exception {
        createUser("root@sjtu.edu.cn", null, Role.SUPERADMIN, UserStatus.ACTIVE, true);
        User student = createUser("disabled@sjtu.edu.cn", null, Role.STUDENT, UserStatus.DISABLED, true);
        String cookie = loginCookie("root@sjtu.edu.cn");

        HttpResponse<String> response = postJson(
            "/api/superadmin/admins",
            cookie,
            Map.of("userId", student.getId())
        );

        assertThat(response.statusCode()).isEqualTo(400);
        assertThat(json(response).get("error").asText()).isEqualTo("USER_NOT_ACTIVE");
        assertThat(users.findById(student.getId()).orElseThrow().getRole()).isEqualTo(Role.STUDENT);
    }

    @Test
    void superadminCanRevokeAdminToStudent() throws Exception {
        createUser("root@sjtu.edu.cn", null, Role.SUPERADMIN, UserStatus.ACTIVE, true);
        User admin = createUser("admin@sjtu.edu.cn", null, Role.ADMIN, UserStatus.ACTIVE, true);
        String cookie = loginCookie("root@sjtu.edu.cn");

        HttpResponse<String> response = delete("/api/superadmin/admins/" + admin.getId(), cookie);
        JsonNode body = json(response);

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(body.get("role").asText()).isEqualTo("student");
        assertThat(users.findById(admin.getId()).orElseThrow().getRole()).isEqualTo(Role.STUDENT);
    }

    @Test
    void superadminCannotRevokeSuperadmin() throws Exception {
        User root = createUser("root@sjtu.edu.cn", null, Role.SUPERADMIN, UserStatus.ACTIVE, true);
        String cookie = loginCookie("root@sjtu.edu.cn");

        HttpResponse<String> response = delete("/api/superadmin/admins/" + root.getId(), cookie);

        assertThat(response.statusCode()).isEqualTo(403);
        assertThat(json(response).get("error").asText()).isEqualTo("CANNOT_REVOKE_SUPERADMIN");
    }

    @Test
    void superadminCanSearchDisableAndEnableUsers() throws Exception {
        createUser("root@sjtu.edu.cn", null, Role.SUPERADMIN, UserStatus.ACTIVE, true);
        User student = createUser("managed@sjtu.edu.cn", "520001", Role.STUDENT, UserStatus.ACTIVE, true);
        String rootCookie = loginCookie("root@sjtu.edu.cn");
        String studentCookie = loginCookie(student.getEmail());

        HttpResponse<String> list = get("/api/superadmin/users?query=managed&role=student", rootCookie);
        assertThat(list.statusCode()).isEqualTo(200);
        assertThat(json(list).get("items")).hasSize(1);
        assertThat(json(list).get("items").get(0).get("email").asText()).isEqualTo(student.getEmail());

        HttpResponse<String> disabled = putJson(
            "/api/superadmin/users/" + student.getId() + "/status",
            rootCookie,
            Map.of("status", "disabled", "reason", "Repeated policy violations")
        );
        assertThat(disabled.statusCode()).isEqualTo(200);
        assertThat(json(disabled).get("status").asText()).isEqualTo("disabled");
        assertThat(get("/api/account/me", studentCookie).statusCode()).isEqualTo(401);

        HttpResponse<String> enabled = putJson(
            "/api/superadmin/users/" + student.getId() + "/status",
            rootCookie,
            Map.of("status", "active")
        );
        assertThat(enabled.statusCode()).isEqualTo(200);
        assertThat(get("/api/account/me", studentCookie).statusCode()).isEqualTo(401);
        assertThat(login(student.getEmail(), LOGIN_PASSWORD).statusCode()).isEqualTo(200);
    }

    @Test
    void accountNotificationsAreRecipientScopedAndReadIsIdempotent() throws Exception {
        createUser("root@sjtu.edu.cn", null, Role.SUPERADMIN, UserStatus.ACTIVE, true);
        User student = createUser("notify@sjtu.edu.cn", null, Role.STUDENT, UserStatus.ACTIVE, true);
        User other = createUser("other-notify@sjtu.edu.cn", null, Role.STUDENT, UserStatus.ACTIVE, true);
        String rootCookie = loginCookie("root@sjtu.edu.cn");

        assertThat(postJson(
            "/api/superadmin/admins",
            rootCookie,
            Map.of("userId", student.getId())
        ).statusCode()).isEqualTo(200);

        String studentCookie = loginCookie(student.getEmail());
        String otherCookie = loginCookie(other.getEmail());
        JsonNode page = json(get("/api/account/notifications", studentCookie));
        assertThat(page.get("items")).hasSize(1);
        JsonNode notification = page.get("items").get(0);
        assertThat(notification.get("templateKey").asText()).isEqualTo("account.promotedAdmin");
        long notificationId = notification.get("id").asLong();

        assertThat(json(get("/api/account/notifications/unread-count", studentCookie)).get("count").asLong())
            .isEqualTo(1);
        assertThat(putJson(
            "/api/account/notifications/" + notificationId + "/read",
            otherCookie,
            Map.of()
        ).statusCode()).isEqualTo(404);
        assertThat(putJson(
            "/api/account/notifications/" + notificationId + "/read",
            studentCookie,
            Map.of()
        ).statusCode()).isEqualTo(200);
        assertThat(putJson(
            "/api/account/notifications/" + notificationId + "/read",
            studentCookie,
            Map.of()
        ).statusCode()).isEqualTo(200);
        assertThat(json(get("/api/account/notifications/unread-count", studentCookie)).get("count").asLong())
            .isZero();
    }
}
