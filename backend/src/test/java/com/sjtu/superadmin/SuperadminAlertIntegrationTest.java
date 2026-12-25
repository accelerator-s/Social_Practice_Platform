package com.sjtu.superadmin;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.sjtu.superadmin.domain.AlertLevel;
import com.sjtu.superadmin.domain.AlertStatus;
import com.sjtu.superadmin.domain.AuditLog;
import com.sjtu.superadmin.domain.OpsAlert;
import com.sjtu.superadmin.domain.RequestMetricBucket;
import com.sjtu.superadmin.service.AlertRuleService;
import com.sjtu.superadmin.service.UploadAnomalyRecorder;
import com.sjtu.support.security.SecurityRateLimit;
import com.sjtu.support.security.RateLimitService;
import com.sjtu.user.domain.Role;
import com.sjtu.user.domain.User;
import java.net.http.HttpResponse;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

// 告警中心：列表形状、确认/静默状态机与规则触发。
class SuperadminAlertIntegrationTest extends SuperadminOpsTestSupport {

    @Autowired
    AlertRuleService alertRules;

    @Autowired
    RateLimitService rateLimitService;

    @Test
    void listReturnsAlertsNewestFirstWithFormattedTime() throws Exception {
        createUser("root@sjtu.edu.cn", "超管", Role.SUPERADMIN);
        String root = loginCookie("root@sjtu.edu.cn");
        insertAlert(AlertStatus.FIRING, "alert:test-old", Instant.now().minus(2, ChronoUnit.HOURS));
        insertAlert(AlertStatus.FIRING, "alert:test-new", Instant.now());

        JsonNode list = json(get("/api/superadmin/alerts", root));
        assertThat(list).hasSize(2);
        assertThat(list.get(0).get("id").asLong()).isPositive();
        assertThat(list.get(0).get("level").asText()).isEqualTo("warning");
        assertThat(list.get(0).get("title").asText()).isEqualTo("测试告警");
        assertThat(list.get(0).get("source").asText()).isEqualTo("test");
        assertThat(list.get(0).get("status").asText()).isEqualTo("firing");
        assertThat(list.get(0).get("at").asText()).matches("\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}");
        // 按最近触发时间倒序。
        assertThat(opsAlerts.findById(list.get(0).get("id").asLong()).orElseThrow().getDedupeKey())
            .isEqualTo("alert:test-new");
    }

    @Test
    void acknowledgeFlowAndErrorBranches() throws Exception {
        User root = createUser("root@sjtu.edu.cn", "超管", Role.SUPERADMIN);
        String cookie = loginCookie("root@sjtu.edu.cn");
        OpsAlert firing = insertAlert(AlertStatus.FIRING, "alert:test-ack", Instant.now());

        HttpResponse<String> acknowledged = put(
            "/api/superadmin/alerts/" + firing.getId() + "/status",
            cookie,
            Map.of("status", "acknowledged")
        );
        assertThat(acknowledged.statusCode()).isEqualTo(200);
        assertThat(json(acknowledged).get("status").asText()).isEqualTo("acknowledged");
        OpsAlert saved = opsAlerts.findById(firing.getId()).orElseThrow();
        assertThat(saved.getStatus()).isEqualTo(AlertStatus.ACKNOWLEDGED);
        assertThat(saved.getStatusChangedBy()).isEqualTo(root.getId());
        assertThat(saved.getStatusChangedAt()).isNotNull();

        // 只有 firing 状态可以流转，重复操作报冲突。
        HttpResponse<String> twice = put(
            "/api/superadmin/alerts/" + firing.getId() + "/status",
            cookie,
            Map.of("status", "silenced")
        );
        assertThat(twice.statusCode()).isEqualTo(409);
        assertThat(json(twice).get("error").asText()).isEqualTo("ALERT_NOT_FIRING");

        OpsAlert another = insertAlert(AlertStatus.FIRING, "alert:test-bad", Instant.now());
        HttpResponse<String> invalid = put(
            "/api/superadmin/alerts/" + another.getId() + "/status",
            cookie,
            Map.of("status", "resolved")
        );
        assertThat(invalid.statusCode()).isEqualTo(400);
        assertThat(json(invalid).get("error").asText()).isEqualTo("INVALID_ALERT_STATUS");

        HttpResponse<String> missing = put(
            "/api/superadmin/alerts/999999/status",
            cookie,
            Map.of("status", "acknowledged")
        );
        assertThat(missing.statusCode()).isEqualTo(404);
        assertThat(json(missing).get("error").asText()).isEqualTo("ALERT_NOT_FOUND");

        // 状态操作落审计。
        assertThat(auditLogs.findAll())
            .anySatisfy(log -> {
                assertThat(log.getAction()).isEqualTo("alert.acknowledge");
                assertThat(log.getActorName()).isEqualTo("超管");
                assertThat(log.getTargetId()).isEqualTo(String.valueOf(firing.getId()));
            });
    }

    @Test
    void silenceWritesAuditTrail() throws Exception {
        createUser("root@sjtu.edu.cn", "超管", Role.SUPERADMIN);
        String cookie = loginCookie("root@sjtu.edu.cn");
        OpsAlert firing = insertAlert(AlertStatus.FIRING, "alert:test-silence", Instant.now());

        HttpResponse<String> silenced = put(
            "/api/superadmin/alerts/" + firing.getId() + "/status",
            cookie,
            Map.of("status", "silenced")
        );
        assertThat(silenced.statusCode()).isEqualTo(200);
        assertThat(json(silenced).get("status").asText()).isEqualTo("silenced");
        assertThat(auditLogs.findAll())
            .anyMatch(log -> "alert.silence".equals(log.getAction()));
    }

    @Test
    void loginLockRuleFiresOnceAndRespectsRefireWindow() {
        for (int i = 0; i < 3; i++) {
            insertLockedAccount("locked" + i + "@sjtu.edu.cn");
        }

        alertRules.evaluateOnce();
        OpsAlert alert = opsAlerts.findByDedupeKey("alert:login-locks").orElseThrow();
        assertThat(alert.getStatus()).isEqualTo(AlertStatus.FIRING);
        assertThat(alert.getLevel()).isEqualTo(AlertLevel.WARNING);
        // 首次触发由系统记审计。
        assertThat(auditLogs.findAll())
            .anySatisfy(log -> {
                assertThat(log.getAction()).isEqualTo("alert.fire");
                assertThat(log.getActorName()).isEqualTo("系统");
                assertThat(log.getActorId()).isNull();
            });

        // 再评估只刷新触发时间，不再新增告警与审计。
        long auditCount = auditLogs.count();
        alertRules.evaluateOnce();
        assertThat(opsAlerts.count()).isEqualTo(1);
        assertThat(auditLogs.count()).isEqualTo(auditCount);

        // 确认后 30 分钟内再命中保持 acknowledged，只刷 lastFiredAt。
        alert = opsAlerts.findByDedupeKey("alert:login-locks").orElseThrow();
        alert.setStatus(AlertStatus.ACKNOWLEDGED);
        alert.setStatusChangedAt(Instant.now());
        opsAlerts.save(alert);
        alertRules.evaluateOnce();
        assertThat(opsAlerts.findByDedupeKey("alert:login-locks").orElseThrow().getStatus())
            .isEqualTo(AlertStatus.ACKNOWLEDGED);

        // 超过 refire 窗口后再命中翻回 firing。
        alert = opsAlerts.findByDedupeKey("alert:login-locks").orElseThrow();
        alert.setStatusChangedAt(Instant.now().minus(31, ChronoUnit.MINUTES));
        opsAlerts.save(alert);
        alertRules.evaluateOnce();
        assertThat(opsAlerts.findByDedupeKey("alert:login-locks").orElseThrow().getStatus())
            .isEqualTo(AlertStatus.FIRING);
        assertThat(auditLogs.count()).isEqualTo(auditCount + 1);
    }

    @Test
    void accountLockImmediatelyCreatesActionableAlertAndGovernanceFlag() throws Exception {
        createUser("root@sjtu.edu.cn", "超管", Role.SUPERADMIN);
        User locked = createUser("locked@sjtu.edu.cn", "被锁用户", Role.STUDENT);
        String root = loginCookie("root@sjtu.edu.cn");

        for (int i = 0; i < 5; i++) {
            rateLimitService.recordLoginFailure("10.0.0.8", locked.getEmail());
        }

        OpsAlert alert = opsAlerts.findByDedupeKey("alert:login-lock:locked@sjtu.edu.cn").orElseThrow();
        assertThat(alert.getStatus()).isEqualTo(AlertStatus.FIRING);
        assertThat(governanceFlags.findBySubjectTypeAndSubjectIdAndRuleKey(
            com.sjtu.superadmin.domain.FlagSubjectType.USER, locked.getId(), "user.login-locked"))
            .isPresent();

        JsonNode listed = json(get("/api/superadmin/alerts", root)).get(0);
        assertThat(listed.get("loginAccount").asText()).isEqualTo("locked@sjtu.edu.cn");
        assertThat(listed.get("unlockAvailable").asBoolean()).isTrue();

        HttpResponse<String> unlocked = put(
            "/api/superadmin/alerts/" + alert.getId() + "/unlock-login", root, null);
        assertThat(unlocked.statusCode()).isEqualTo(200);
        assertThat(json(unlocked).get("unlockAvailable").asBoolean()).isFalse();
        assertThat(json(unlocked).get("status").asText()).isEqualTo("acknowledged");
        assertThat(rateLimits.findByRateKey("login:email:locked@sjtu.edu.cn")).isEmpty();
        assertThat(auditLogs.findAll()).anyMatch(log -> "login-lock.unlock".equals(log.getAction())
            && locked.getId().toString().equals(log.getTargetId()));
        long count = auditLogs.count();
        assertThat(put("/api/superadmin/alerts/" + alert.getId() + "/unlock-login", root, null).statusCode())
            .isEqualTo(409);
        assertThat(auditLogs.count()).isEqualTo(count);
    }

    @Test
    void errorRateAndLatencyRulesFireFromMetricBuckets() {
        // 全局错误率 10% > 阈值 5%；同一路径请求 30 次、p95 900ms > 阈值 800ms。
        insertBucket("/api/results", 30, 3, 900);

        alertRules.evaluateOnce();

        OpsAlert errorRate = opsAlerts.findByDedupeKey("alert:error-rate").orElseThrow();
        assertThat(errorRate.getLevel()).isEqualTo(AlertLevel.CRITICAL);
        assertThat(errorRate.getTitle()).contains("错误率");
        OpsAlert latency = opsAlerts.findByDedupeKey("alert:p95:/api/results").orElseThrow();
        assertThat(latency.getLevel()).isEqualTo(AlertLevel.WARNING);
        assertThat(latency.getTitle()).contains("/api/results");
    }

    @Test
    void uploadAnomalyRuleFiresFromRejectedAudits() {
        // 阈值 3（application-test.yml），先差一条不触发，补齐后触发。
        insertUploadRejected("INVALID_AVATAR");
        insertUploadRejected("AVATAR_TOO_LARGE");
        alertRules.evaluateOnce();
        assertThat(opsAlerts.findByDedupeKey("alert:upload-anomaly")).isEmpty();

        insertUploadRejected("CONTENT_IMAGE_RATE_LIMITED");
        alertRules.evaluateOnce();
        OpsAlert alert = opsAlerts.findByDedupeKey("alert:upload-anomaly").orElseThrow();
        assertThat(alert.getStatus()).isEqualTo(AlertStatus.FIRING);
        assertThat(alert.getLevel()).isEqualTo(AlertLevel.WARNING);
        assertThat(alert.getSource()).isEqualTo("upload-guard");
        assertThat(alert.getTitle()).contains("上传被拒 3 次");

        // 幂等：再评估不重复建告警。
        alertRules.evaluateOnce();
        assertThat(opsAlerts.count()).isEqualTo(1);
    }

    private void insertUploadRejected(String errorCode) {
        AuditLog log = new AuditLog();
        log.setActorId(1L);
        log.setActorName("学生");
        log.setAction(UploadAnomalyRecorder.ACTION);
        log.setTargetType("upload");
        log.setTargetId("avatar");
        log.setDetail(errorCode);
        auditLogs.save(log);
    }

    @Test
    void statusFilterRunsBeforePaginationAndTiesHaveStableOrder() throws Exception {
        createUser("root@sjtu.edu.cn", "超管", Role.SUPERADMIN);
        String root = loginCookie("root@sjtu.edu.cn");
        Instant now = Instant.now();
        OpsAlert earlier = insertAlert(AlertStatus.FIRING, "older", now.minusSeconds(60));
        OpsAlert later = insertAlert(AlertStatus.FIRING, "newer", now.minusSeconds(60));
        insertAlert(AlertStatus.ACKNOWLEDGED, "closed", now);
        String path = "/api/superadmin/alerts?size=1&status=firing";
        HttpResponse<String> page = get(path, root);
        assertThat(page.headers().firstValue("X-Total-Count")).contains("2");
        assertThat(json(page).get(0).get("id").asLong()).isEqualTo(later.getId());
        assertThat(json(get(path + "&page=1", root)).get(0).get("id").asLong()).isEqualTo(earlier.getId());
        assertThat(get(path + "&page=-1", root).statusCode()).isEqualTo(400);
        assertThat(get("/api/superadmin/alerts?status=unknown", root).statusCode()).isEqualTo(400);
    }

    private OpsAlert insertAlert(AlertStatus status, String dedupeKey, Instant firedAt) {
        OpsAlert alert = new OpsAlert();
        alert.setLevel(AlertLevel.WARNING);
        alert.setTitle("测试告警");
        alert.setSource("test");
        alert.setDedupeKey(dedupeKey);
        alert.setStatus(status);
        alert.setFirstFiredAt(firedAt);
        alert.setLastFiredAt(firedAt);
        return opsAlerts.save(alert);
    }

    private void insertLockedAccount(String email) {
        SecurityRateLimit limit = new SecurityRateLimit();
        limit.setRateKey("login:email:" + email);
        limit.setRequestCount(10);
        limit.setWindowStartedAt(Instant.now());
        limit.setLockedUntil(Instant.now().plus(10, ChronoUnit.MINUTES));
        rateLimits.save(limit);
    }

    private void insertBucket(String path, int requests, int errors, int p95) {
        RequestMetricBucket bucket = new RequestMetricBucket();
        bucket.setBucketStart(Instant.now().truncatedTo(ChronoUnit.MINUTES));
        bucket.setPath(path);
        bucket.setRequestCount(requests);
        bucket.setErrorCount(errors);
        bucket.setTotalMillis(requests * 200L);
        bucket.setP95Millis(p95);
        metricBuckets.save(bucket);
    }
}
