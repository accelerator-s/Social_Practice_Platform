package com.sjtu.superadmin;

import static org.assertj.core.api.Assertions.assertThat;

import com.sjtu.user.domain.Role;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

// 运维台端点的访问边界：只有超管可用，未登录 401、其他角色 403。
class SuperadminOpsAccessTest extends SuperadminOpsTestSupport {

    private static final List<String> READ_ENDPOINTS = List.of(
        "/api/superadmin/overview",
        "/api/superadmin/overview/trends",
        "/api/superadmin/governance",
        "/api/superadmin/monitoring",
        "/api/superadmin/alerts",
        "/api/superadmin/audit-logs",
        "/api/superadmin/stats"
    );

    @Test
    void readEndpointsOnlyOpenToSuperadmin() throws Exception {
        createUser("student@sjtu.edu.cn", "学生", Role.STUDENT);
        createUser("admin@sjtu.edu.cn", "管理员", Role.ADMIN);
        createUser("root@sjtu.edu.cn", "超管", Role.SUPERADMIN);
        String student = loginCookie("student@sjtu.edu.cn");
        String admin = loginCookie("admin@sjtu.edu.cn");
        String root = loginCookie("root@sjtu.edu.cn");

        for (String path : READ_ENDPOINTS) {
            assertThat(get(path, null).statusCode()).as("%s 未登录", path).isEqualTo(401);
            assertThat(get(path, student).statusCode()).as("%s 学生", path).isEqualTo(403);
            assertThat(get(path, admin).statusCode()).as("%s 管理员", path).isEqualTo(403);
            assertThat(get(path, root).statusCode()).as("%s 超管", path).isEqualTo(200);
        }
    }

    @Test
    void writeEndpointsOnlyOpenToSuperadmin() throws Exception {
        createUser("student@sjtu.edu.cn", "学生", Role.STUDENT);
        createUser("admin@sjtu.edu.cn", "管理员", Role.ADMIN);
        createUser("root@sjtu.edu.cn", "超管", Role.SUPERADMIN);
        String student = loginCookie("student@sjtu.edu.cn");
        String admin = loginCookie("admin@sjtu.edu.cn");
        String root = loginCookie("root@sjtu.edu.cn");

        String dispose = "/api/superadmin/governance/flags/1/dispose";
        assertThat(put(dispose, null, null).statusCode()).isEqualTo(401);
        assertThat(put(dispose, student, null).statusCode()).isEqualTo(403);
        assertThat(put(dispose, admin, null).statusCode()).isEqualTo(403);
        // 超管过了权限关后才走到资源校验，不存在的标记应是 404。
        assertThat(put("/api/superadmin/governance/flags/999999/dispose", root, null).statusCode()).isEqualTo(404);

        String status = "/api/superadmin/alerts/1/status";
        Map<String, Object> body = Map.of("status", "acknowledged");
        assertThat(put(status, null, body).statusCode()).isEqualTo(401);
        assertThat(put(status, student, body).statusCode()).isEqualTo(403);
        assertThat(put(status, admin, body).statusCode()).isEqualTo(403);
        assertThat(put("/api/superadmin/alerts/999999/status", root, body).statusCode()).isEqualTo(404);
    }
}
