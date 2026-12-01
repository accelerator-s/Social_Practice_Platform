package com.sjtu.activity.domain;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.*;

// countMode 仅对选修组有意义：exact 恰好 M 项、min 至少 M 项、max 至多 M 项，M 允许为 0。
public record ActivityPolicy(String mode, String group, int choices, String countMode, boolean reviewRequired,
    String registrationDeadline, String cancelDeadline, String startTime,
    boolean deadlineReminder, boolean startReminder, boolean preventConflict) {
    private static final ObjectMapper JSON = new ObjectMapper();
    public static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");
    public static ActivityPolicy legacy() { return new ActivityPolicy("optional", "", 0, "", true, null, null, "09:00", false, false, false); }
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
    public static boolean countModeValid(String countMode) { return "exact".equals(countMode) || "min".equals(countMode) || "max".equals(countMode); }
    // 组内参加项数的下界：至多 M 项时没有下界，其余情况不得少于 M。
    public int countFloor() { return "max".equals(countMode) ? 0 : choices; }
    public boolean acceptsCount(int size) {
        if ("exact".equals(countMode)) return size == choices;
        if ("min".equals(countMode)) return size >= choices;
        if ("max".equals(countMode)) return size <= choices;
        throw new IllegalStateException("未知的参加项数规则：" + countMode);
    }
}
