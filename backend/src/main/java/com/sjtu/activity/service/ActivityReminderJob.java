package com.sjtu.activity.service;
import com.sjtu.activity.domain.ActivityPolicy;
import com.sjtu.activity.repository.ActivityRepository;
import org.springframework.stereotype.Component;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import java.time.LocalDateTime;
@Component
@ConditionalOnProperty(name="app.activity.reminders.enabled",havingValue="true",matchIfMissing=true)
public class ActivityReminderJob {
    private final ActivityRepository activities; private final ActivityPolicyService policies;
    public ActivityReminderJob(ActivityRepository activities, ActivityPolicyService policies) { this.activities=activities;this.policies=policies; }
    @Scheduled(fixedDelayString="${app.activity.reminders.delay:PT1M}")
    public void run() {
        LocalDateTime now=LocalDateTime.now(ActivityPolicy.ZONE);
        for(var a:activities.findByArchivedAtIsNull()) policies.remind(a.getId(),now);
    }
}
