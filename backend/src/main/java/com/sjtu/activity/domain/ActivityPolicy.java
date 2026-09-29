package com.sjtu.activity.domain;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.*;

public record ActivityPolicy(String mode, String group, int choices, boolean reviewRequired,
    String registrationDeadline, String cancelDeadline, String startTime,
    boolean deadlineReminder, boolean startReminder, boolean preventConflict) {
    private static final ObjectMapper JSON = new ObjectMapper();
    public static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");
    public static ActivityPolicy legacy() { return new ActivityPolicy("optional", "", 0, true, null, null, "09:00", false, false, false); }
    public static ActivityPolicy of(Activity activity) {
        if (activity.getPolicyJson() == null) return legacy();
        try { return JSON.readValue(activity.getPolicyJson(), ActivityPolicy.class); }
        catch (Exception e) { throw new IllegalStateException("活动规则数据损坏", e); }
    }
    public String json() { try { return JSON.writeValueAsString(this); } catch (Exception e) { throw new IllegalStateException(e); } }
    public LocalDateTime starts(Activity a) { return a.getStartDate().atTime(startTime == null || startTime.isBlank() ? LocalTime.of(9,0) : LocalTime.parse(startTime)); }
    public LocalDateTime deadline(Activity a) { return registrationDeadline == null || registrationDeadline.isBlank()
        ? (a.getEndDate() == null ? a.getStartDate() : a.getEndDate()).atTime(LocalTime.MAX) : LocalDateTime.parse(registrationDeadline); }
    public LocalDateTime cancelUntil(Activity a) { return cancelDeadline == null || cancelDeadline.isBlank() ? deadline(a) : LocalDateTime.parse(cancelDeadline); }
    public boolean required() { return "required".equals(mode); }
    public boolean choice() { return "choice".equals(mode); }
}
