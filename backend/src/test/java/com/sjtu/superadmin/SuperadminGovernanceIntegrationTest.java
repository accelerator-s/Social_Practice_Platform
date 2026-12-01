package com.sjtu.superadmin;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.sjtu.superadmin.domain.FlagStatus;
import com.sjtu.superadmin.domain.FlagSubjectType;
import com.sjtu.superadmin.domain.GovernanceFlag;
import com.sjtu.user.domain.Role;
import com.sjtu.user.domain.User;
import com.sjtu.user.domain.UserStatus;
import com.sjtu.superadmin.service.GovernanceScanService;
import com.sjtu.support.security.SecurityRateLimit;
import java.net.http.HttpResponse;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

// 用户治理：标记列表形状、处置流转与审核台 flagged 统计联动。
class SuperadminGovernanceIntegrationTest extends SuperadminOpsTestSupport {

    @Autowired
    GovernanceScanService governanceScanner;

    @Test
    void listSplitsFlagsBySubjectType() throws Exception {
        createUser("root@sjtu.edu.cn", "超管", Role.SUPERADMIN);
        String root = loginCookie("root@sjtu.edu.cn");
        User target = createUser("target@sjtu.edu.cn", "异常账号", Role.STUDENT);
        GovernanceFlag userFlag = insertFlag(FlagSubjectType.USER, target.getId(), "异常账号", null, "user.login-locked");
        GovernanceFlag contentFlag = insertFlag(FlagSubjectType.CONTENT, 202L, "可疑成果", "某项目", "content.external-link");

        JsonNode body = json(get("/api/superadmin/governance", root));
        assertThat(body.get("flaggedUsers")).hasSize(1);
        JsonNode flaggedUser = body.get("flaggedUsers").get(0);
        assertThat(flaggedUser.get("id").asText()).isEqualTo(String.valueOf(userFlag.getId()));
        assertThat(flaggedUser.get("name").asText()).isEqualTo("异常账号");
        assertThat(flaggedUser.get("userId").asLong()).isEqualTo(target.getId());
        assertThat(flaggedUser.get("email").asText()).isEqualTo("target@sjtu.edu.cn");
        assertThat(flaggedUser.get("accountStatus").asText()).isEqualTo("active");
        assertThat(flaggedUser.get("reason").asText()).isEqualTo("测试原因");
        assertThat(flaggedUser.get("status").asText()).isEqualTo("active");

        assertThat(body.get("flaggedContent")).hasSize(1);
        JsonNode flaggedContent = body.get("flaggedContent").get(0);
        assertThat(flaggedContent.get("id").asText()).isEqualTo(String.valueOf(contentFlag.getId()));
        assertThat(flaggedContent.get("title").asText()).isEqualTo("可疑成果");
        assertThat(flaggedContent.get("project").asText()).isEqualTo("某项目");
        assertThat(flaggedContent.get("status").asText()).isEqualTo("active");
    }

    @Test
    void disposeMarksHandledAndRejectsRepeat() throws Exception {
        User root = createUser("root@sjtu.edu.cn", "超管", Role.SUPERADMIN);
        String cookie = loginCookie("root@sjtu.edu.cn");
        GovernanceFlag flag = insertFlag(FlagSubjectType.USER, 101L, "异常账号", null, "user.login-locked");

        HttpResponse<String> disposed = put(
            "/api/superadmin/governance/flags/" + flag.getId() + "/dispose", cookie, null);
        assertThat(disposed.statusCode()).isEqualTo(200);
        JsonNode body = json(disposed);
        assertThat(body.get("id").asText()).isEqualTo(String.valueOf(flag.getId()));
        assertThat(body.get("type").asText()).isEqualTo("user");
        assertThat(body.get("status").asText()).isEqualTo("handled");

        GovernanceFlag saved = governanceFlags.findById(flag.getId()).orElseThrow();
        assertThat(saved.getStatus()).isEqualTo(FlagStatus.HANDLED);
        assertThat(saved.getHandledBy()).isEqualTo(root.getId());
        assertThat(saved.getHandledAt()).isNotNull();

        HttpResponse<String> repeat = put(
            "/api/superadmin/governance/flags/" + flag.getId() + "/dispose", cookie, null);
        assertThat(repeat.statusCode()).isEqualTo(409);
        assertThat(json(repeat).get("error").asText()).isEqualTo("FLAG_ALREADY_HANDLED");

        // 处置动作落审计，标注主体类型。
        assertThat(auditLogs.findAll())
            .anySatisfy(log -> {
                assertThat(log.getAction()).isEqualTo("governance.dispose-user");
                assertThat(log.getActorName()).isEqualTo("超管");
                assertThat(log.getIp()).isNotBlank();
            });
    }

    @Test
    void disposeContentUsesContentAction() throws Exception {
        createUser("root@sjtu.edu.cn", "超管", Role.SUPERADMIN);
        String cookie = loginCookie("root@sjtu.edu.cn");
        GovernanceFlag flag = insertFlag(FlagSubjectType.CONTENT, 202L, "可疑成果", "某项目", "content.external-link");

        HttpResponse<String> disposed = put(
            "/api/superadmin/governance/flags/" + flag.getId() + "/dispose", cookie, null);
        assertThat(disposed.statusCode()).isEqualTo(200);
        assertThat(json(disposed).get("type").asText()).isEqualTo("content");
        assertThat(auditLogs.findAll())
            .anyMatch(log -> "governance.dispose-content".equals(log.getAction()));
    }

    @Test
    void allowlistSuppressesRuleUntilExplicitlyRemoved() throws Exception {
        createUser("root@sjtu.edu.cn", "超管", Role.SUPERADMIN);
        User target = createUser("allowlisted@sjtu.edu.cn", "白名单用户", Role.STUDENT);
        String cookie = loginCookie("root@sjtu.edu.cn");
        GovernanceFlag flag = insertFlag(
            FlagSubjectType.USER, target.getId(), target.getName(), null, "user.login-locked");

        HttpResponse<String> allowed = put(
            "/api/superadmin/governance/flags/" + flag.getId() + "/allowlist", cookie, null);
        assertThat(allowed.statusCode()).isEqualTo(200);
        assertThat(json(allowed).get("status").asText()).isEqualTo("allowlisted");

        SecurityRateLimit lock = new SecurityRateLimit();
        lock.setRateKey("login:email:" + target.getEmail());
        lock.setRequestCount(5);
        lock.setWindowStartedAt(Instant.now());
        lock.setLockedUntil(Instant.now().plus(10, ChronoUnit.MINUTES));
        rateLimits.save(lock);
        governanceScanner.scanOnce();
        assertThat(governanceFlags.findById(flag.getId()).orElseThrow().getStatus())
            .isEqualTo(FlagStatus.ALLOWLISTED);

        HttpResponse<String> removed = put(
            "/api/superadmin/governance/flags/" + flag.getId() + "/remove-allowlist", cookie, null);
        assertThat(removed.statusCode()).isEqualTo(200);
        assertThat(json(removed).get("status").asText()).isEqualTo("handled");
    }

    @Test
    void disableActionDisablesActualUser() throws Exception {
        createUser("root@sjtu.edu.cn", "超管", Role.SUPERADMIN);
        User target = createUser("disable@sjtu.edu.cn", "异常用户", Role.STUDENT);
        String cookie = loginCookie("root@sjtu.edu.cn");
        GovernanceFlag flag = insertFlag(
            FlagSubjectType.USER, target.getId(), target.getName(), null, "user.login-locked");

        HttpResponse<String> disabled = put(
            "/api/superadmin/governance/flags/" + flag.getId() + "/disable-user", cookie, null);
        assertThat(disabled.statusCode()).isEqualTo(200);
        assertThat(users.findById(target.getId()).orElseThrow().getStatus()).isEqualTo(UserStatus.DISABLED);
        assertThat(governanceFlags.findById(flag.getId()).orElseThrow().getStatus()).isEqualTo(FlagStatus.HANDLED);
        assertThat(auditLogs.findAll()).anyMatch(log -> "user.disable".equals(log.getAction()));
    }

    @Test
    void reviewStatsFlaggedFollowsActiveCount() throws Exception {
        createUser("root@sjtu.edu.cn", "超管", Role.SUPERADMIN);
        createUser("admin@sjtu.edu.cn", "管理员", Role.ADMIN);
        String root = loginCookie("root@sjtu.edu.cn");
        String admin = loginCookie("admin@sjtu.edu.cn");
        GovernanceFlag first = insertFlag(FlagSubjectType.USER, 101L, "账号甲", null, "user.login-locked");
        insertFlag(FlagSubjectType.CONTENT, 202L, "内容乙", "某项目", "content.external-link");

        assertThat(json(get("/api/admin/projects/review-stats", admin)).get("flagged").asLong()).isEqualTo(2);

        assertThat(put("/api/superadmin/governance/flags/" + first.getId() + "/dispose", root, null)
            .statusCode()).isEqualTo(200);
        assertThat(json(get("/api/admin/projects/review-stats", admin)).get("flagged").asLong()).isEqualTo(1);
    }

    private GovernanceFlag insertFlag(
        FlagSubjectType type,
        Long subjectId,
        String label,
        String context,
        String ruleKey
    ) {
        GovernanceFlag flag = new GovernanceFlag();
        flag.setSubjectType(type);
        flag.setSubjectId(subjectId);
        flag.setSubjectLabel(label);
        flag.setContextLabel(context);
        flag.setRuleKey(ruleKey);
        flag.setReason("测试原因");
        flag.setStatus(FlagStatus.ACTIVE);
        flag.setDetectedAt(Instant.now());
        return governanceFlags.save(flag);
    }
}
