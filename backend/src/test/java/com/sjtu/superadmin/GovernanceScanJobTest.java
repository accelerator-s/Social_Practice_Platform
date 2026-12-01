package com.sjtu.superadmin;

import static org.assertj.core.api.Assertions.assertThat;

import com.sjtu.superadmin.domain.FlagStatus;
import com.sjtu.superadmin.domain.FlagSubjectType;
import com.sjtu.superadmin.domain.GovernanceFlag;
import com.sjtu.superadmin.service.GovernanceScanService;
import com.sjtu.support.security.SecurityRateLimit;
import com.sjtu.user.domain.Role;
import com.sjtu.user.domain.User;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

// 治理扫描规则：命中生成标记、重跑幂等、处置后复发翻回 active。
class GovernanceScanJobTest extends SuperadminOpsTestSupport {

    @Autowired
    GovernanceScanService scanner;

    @Test
    void loginLockedFlagIsIdempotentAndReactivatesAfterDisposal() {
        User locked = createUser("locked@sjtu.edu.cn", "被锁账号", Role.STUDENT);
        SecurityRateLimit limit = new SecurityRateLimit();
        limit.setRateKey("login:email:locked@sjtu.edu.cn");
        limit.setRequestCount(10);
        limit.setWindowStartedAt(Instant.now());
        limit.setLockedUntil(Instant.now().plus(10, ChronoUnit.MINUTES));
        rateLimits.save(limit);

        scanner.scanOnce();
        scanner.scanOnce();

        GovernanceFlag flag = governanceFlags
            .findBySubjectTypeAndSubjectIdAndRuleKey(FlagSubjectType.USER, locked.getId(), "user.login-locked")
            .orElseThrow();
        assertThat(flag.getStatus()).isEqualTo(FlagStatus.ACTIVE);
        assertThat(flag.getSubjectLabel()).isEqualTo("被锁账号");
        assertThat(flag.getReason()).isEqualTo("登录失败次数过多，触发锁定");
        assertThat(governanceFlags.count()).isEqualTo(1);

        // 处置后规则再次命中，标记翻回 active 并清掉处置痕迹。
        flag.setStatus(FlagStatus.HANDLED);
        flag.setHandledAt(Instant.now());
        flag.setHandledBy(999L);
        governanceFlags.save(flag);
        scanner.scanOnce();

        GovernanceFlag reactivated = governanceFlags.findById(flag.getId()).orElseThrow();
        assertThat(reactivated.getStatus()).isEqualTo(FlagStatus.ACTIVE);
        assertThat(reactivated.getHandledAt()).isNull();
        assertThat(reactivated.getHandledBy()).isNull();
        assertThat(governanceFlags.count()).isEqualTo(1);
    }

    @Test
    void lockExpiredOrUnknownEmailProducesNoFlag() {
        // 锁已过期或对应不到用户时不产生标记。
        createUser("fine@sjtu.edu.cn", "正常账号", Role.STUDENT);
        SecurityRateLimit expired = new SecurityRateLimit();
        expired.setRateKey("login:email:fine@sjtu.edu.cn");
        expired.setRequestCount(10);
        expired.setWindowStartedAt(Instant.now());
        expired.setLockedUntil(Instant.now().minus(1, ChronoUnit.MINUTES));
        rateLimits.save(expired);

        SecurityRateLimit unknown = new SecurityRateLimit();
        unknown.setRateKey("login:email:ghost@sjtu.edu.cn");
        unknown.setRequestCount(10);
        unknown.setWindowStartedAt(Instant.now());
        unknown.setLockedUntil(Instant.now().plus(10, ChronoUnit.MINUTES));
        rateLimits.save(unknown);

        scanner.scanOnce();
        assertThat(governanceFlags.count()).isZero();
    }

    @Test
    void rejectionRapidAndContentRulesFlagUserAndOutcomes() throws Exception {
        User owner = createUser("owner@sjtu.edu.cn", "负责人", Role.STUDENT);
        createUser("admin@sjtu.edu.cn", "审核员", Role.ADMIN);
        String ownerCookie = loginCookie("owner@sjtu.edu.cn");
        String adminCookie = loginCookie("admin@sjtu.edu.cn");
        long projectId = createApprovedProject(ownerCookie, adminCookie);

        // 3 次驳回触发 outcome-rejections；累计 5 次提交落在 10 分钟内触发 rapid-submissions。
        for (int i = 0; i < 3; i++) {
            long outcomeId = submitOutcome(ownerCookie, projectId, "被驳成果" + i, "/img/record.jpg");
            rejectOutcome(adminCookie, outcomeId, "素材不合格");
        }
        long externalId = submitOutcome(ownerCookie, projectId, "外链成果", "https://example.com/demo.mp4");
        long plainId = submitOutcome(ownerCookie, projectId, "普通成果", "/img/record.jpg");

        scanner.scanOnce();

        assertThat(governanceFlags
            .findBySubjectTypeAndSubjectIdAndRuleKey(FlagSubjectType.USER, owner.getId(), "user.outcome-rejections"))
            .isPresent();
        assertThat(governanceFlags
            .findBySubjectTypeAndSubjectIdAndRuleKey(FlagSubjectType.USER, owner.getId(), "user.rapid-submissions"))
            .isPresent();

        GovernanceFlag externalFlag = governanceFlags
            .findBySubjectTypeAndSubjectIdAndRuleKey(FlagSubjectType.CONTENT, externalId, "content.external-link")
            .orElseThrow();
        assertThat(externalFlag.getSubjectLabel()).isEqualTo("外链成果");
        assertThat(externalFlag.getContextLabel()).isEqualTo("治理项目");

        // 账号已被标记，本轮它名下的待审内容一并带出。
        assertThat(governanceFlags
            .findBySubjectTypeAndSubjectIdAndRuleKey(FlagSubjectType.CONTENT, plainId, "content.flagged-submitter"))
            .isPresent();
        assertThat(governanceFlags
            .findBySubjectTypeAndSubjectIdAndRuleKey(FlagSubjectType.CONTENT, externalId, "content.flagged-submitter"))
            .isPresent();

        // 重跑不产生重复标记。
        long total = governanceFlags.count();
        scanner.scanOnce();
        assertThat(governanceFlags.count()).isEqualTo(total);
    }

    @Test
    void fewSubmissionsDoNotTriggerRapidRule() throws Exception {
        User owner = createUser("owner@sjtu.edu.cn", "负责人", Role.STUDENT);
        createUser("admin@sjtu.edu.cn", "审核员", Role.ADMIN);
        String ownerCookie = loginCookie("owner@sjtu.edu.cn");
        String adminCookie = loginCookie("admin@sjtu.edu.cn");
        long projectId = createApprovedProject(ownerCookie, adminCookie);

        for (int i = 0; i < 4; i++) {
            submitOutcome(ownerCookie, projectId, "成果" + i, "/img/record.jpg");
        }
        scanner.scanOnce();
        assertThat(governanceFlags
            .findBySubjectTypeAndSubjectIdAndRuleKey(FlagSubjectType.USER, owner.getId(), "user.rapid-submissions"))
            .isEmpty();
    }
}
