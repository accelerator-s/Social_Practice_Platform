package com.sjtu.activity.dto;

import com.sjtu.activity.domain.Activity;
import com.sjtu.activity.domain.LocationSeqs;
import java.time.LocalDate;
import java.util.List;

// 活动视图，对齐 frontend/shared/data/schema.js 的 Activity。
// 不返回 registerFields，前端会回落默认的姓名/学号/联系方式/备注四项。
public record ActivityResponse(
    String id,
    String projectId,
    String title,
    String date,
    String endDate,
    String place,
    int capacity,
    long enrolled,
    String description,
    String registrationStatus,
    List<Integer> locationSeqs,
    com.sjtu.activity.domain.ActivityPolicy policy
) {
    public static ActivityResponse from(Activity a, long enrolled) {
        return from(a, enrolled, null);
    }

    public static ActivityResponse from(Activity a, long enrolled, String registrationStatus) {
        return new ActivityResponse(
            String.valueOf(a.getId()),
            String.valueOf(a.getProjectId()),
            a.getTitle(),
            date(a.getStartDate()),
            date(a.getEndDate()),
            a.getPlace(),
            a.getCapacity(),
            enrolled,
            a.getDescription(),
            registrationStatus,
            LocationSeqs.parse(a.getLocationSeqs()),
            com.sjtu.activity.domain.ActivityPolicy.of(a)
        );
    }

    private static String date(LocalDate value) {
        return value == null ? null : value.toString();
    }
}
