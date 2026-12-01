package com.sjtu.superadmin.service;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(prefix = "app.ops.scheduling", name = "enabled", havingValue = "true", matchIfMissing = true)
public class AlertRuleJob {

    private final AlertRuleService rules;

    public AlertRuleJob(AlertRuleService rules) {
        this.rules = rules;
    }

    // 每分钟第 15 秒执行，排在指标落库（第 5 秒）之后，评估的是新鲜数据。
    @Scheduled(cron = "15 * * * * *")
    public void evaluate() {
        rules.evaluateOnce();
    }
}
