package com.sjtu.superadmin;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.sjtu.superadmin.domain.AuditLog;
import com.sjtu.user.domain.Role;
import com.sjtu.user.domain.User;
import java.net.http.HttpResponse;
import java.util.Map;
import org.junit.jupiter.api.Test;

// 审计日志：真实操作产生流水、分页与参数校验。
class SuperadminAuditIntegrationTest extends SuperadminOpsTestSupport {

    @Test
    void disableAndEnableUserWriteAuditTrail() throws Exception {
        User root = createUser("root@sjtu.edu.cn", "超管", Role.SUPERADMIN);
        User student = createUser("student@sjtu.edu.cn", "学生甲", Role.STUDENT);
        String cookie = loginCookie("root@sjtu.edu.cn");

        assertThat(put(
            "/api/superadmin/users/" + student.getId() + "/status",
            cookie,
            Map.of("status", "disabled", "reason", "多次违规操作")
        ).statusCode()).isEqualTo(200);
        assertThat(put(
            "/api/superadmin/users/" + student.getId() + "/status",
            cookie,
            Map.of("status", "active")
        ).statusCode()).isEqualTo(200);

        JsonNode page = json(get("/api/superadmin/audit-logs", cookie));
        assertThat(page.get("totalElements").asLong()).isEqualTo(2);
        // 倒序：最新的 enable 在前。
        JsonNode first = page.get("items").get(0);
        assertThat(first.get("action").asText()).isEqualTo("user.enable");
        JsonNode second = page.get("items").get(1);
        assertThat(second.get("action").asText()).isEqualTo("user.disable");
        assertThat(second.get("actor").asText()).isEqualTo("超管");
        assertThat(second.get("target").asText()).isEqualTo("学生甲");
        assertThat(second.get("actorId").asText()).isEqualTo(root.getId().toString());
        assertThat(second.get("targetType").asText()).isEqualTo("user");
        assertThat(second.get("targetId").asText()).isEqualTo(student.getId().toString());
        assertThat(second.get("detail").asText()).isEqualTo("多次违规操作");
        assertThat(second.get("ip").asText()).isNotBlank();
        assertThat(second.get("at").asText()).matches("\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}");

        // actor 存的是快照。
        AuditLog stored = auditLogs.findAll().get(0);
        assertThat(stored.getActorId()).isEqualTo(root.getId());
        assertThat(stored.getTargetId()).isEqualTo(String.valueOf(student.getId()));

        String path = "/api/superadmin/audit-logs?targetUserId=" + student.getId();
        assertThat(json(get(path + "&action=user.disable", cookie)).get("totalElements").asInt()).isOne();
        String reason = java.net.URLEncoder.encode("违规", java.nio.charset.StandardCharsets.UTF_8);
        assertThat(json(get(path + "&query=" + reason, cookie)).get("items")).hasSize(1);
        assertThat(json(get(path + "&query=%25", cookie)).get("items")).isEmpty();
        assertThat(json(get("/api/superadmin/audit-logs?targetUserId=" + root.getId(), cookie))
            .get("items")).isEmpty();
        assertThat(get("/api/superadmin/audit-logs?targetUserId=invalid", cookie).statusCode()).isEqualTo(400);
    }

    @Test
    void paginationSlicesNewestFirst() throws Exception {
        createUser("root@sjtu.edu.cn", "超管", Role.SUPERADMIN);
        String cookie = loginCookie("root@sjtu.edu.cn");
        for (int i = 1; i <= 5; i++) {
            insertLog("action." + i);
        }

        JsonNode firstPage = json(get("/api/superadmin/audit-logs?page=0&size=2", cookie));
        assertThat(firstPage.get("totalElements").asLong()).isEqualTo(5);
        assertThat(firstPage.get("totalPages").asInt()).isEqualTo(3);
        assertThat(firstPage.get("page").asInt()).isEqualTo(0);
        assertThat(firstPage.get("size").asInt()).isEqualTo(2);
        assertThat(firstPage.get("items")).hasSize(2);
        assertThat(firstPage.get("items").get(0).get("action").asText()).isEqualTo("action.5");
        assertThat(firstPage.get("items").get(1).get("action").asText()).isEqualTo("action.4");

        JsonNode lastPage = json(get("/api/superadmin/audit-logs?page=2&size=2", cookie));
        assertThat(lastPage.get("items")).hasSize(1);
        assertThat(lastPage.get("items").get(0).get("action").asText()).isEqualTo("action.1");
    }

    @Test
    void invalidPagingRejected() throws Exception {
        createUser("root@sjtu.edu.cn", "超管", Role.SUPERADMIN);
        String cookie = loginCookie("root@sjtu.edu.cn");

        for (String query : new String[] {"page=-1", "size=0", "size=101"}) {
            HttpResponse<String> response = get("/api/superadmin/audit-logs?" + query, cookie);
            assertThat(response.statusCode()).as(query).isEqualTo(400);
            assertThat(json(response).get("error").asText()).isEqualTo("INVALID_PAGE");
        }
    }

    private void insertLog(String action) {
        AuditLog log = new AuditLog();
        log.setActorId(1L);
        log.setActorName("测试者");
        log.setAction(action);
        log.setTargetType("user");
        log.setTargetId("1");
        log.setTargetLabel("目标");
        log.setIp("127.0.0.1");
        auditLogs.save(log);
    }
}
