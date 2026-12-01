package com.sjtu.activity.dto;

import com.sjtu.activity.domain.Activity;
import com.sjtu.activity.domain.LocationSeqs;
import java.util.List;
import java.time.LocalDate;

// 地图真实活动投影；报名状态仅表示日期和名额，成员资格由报名接口校验。
public record PublicMapActivityResponse(
    String id,
    String projectId,
    String title,
    String date,
    String endDate,
    String place,
    List<Integer> locationSeqs,
    int capacity,
    long enrolled,
    String registrationState,
    com.sjtu.activity.domain.ActivityPolicy policy,
    String description
) {
    public static PublicMapActivityResponse from(Activity a, long enrolled, LocalDate today) {
        LocalDate cutoff = a.getEndDate() == null ? a.getStartDate() : a.getEndDate();
        String state = cutoff == null || today.isAfter(cutoff) ? "ended"
            : a.getCapacity() > 0 && enrolled >= a.getCapacity() ? "full" : "open";
        if (java.time.LocalDateTime.now(com.sjtu.activity.domain.ActivityPolicy.ZONE).isAfter(com.sjtu.activity.domain.ActivityPolicy.of(a).deadline(a))) state = "ended";
        return new PublicMapActivityResponse(
            String.valueOf(a.getId()),
            String.valueOf(a.getProjectId()),
            a.getTitle(),
            a.getStartDate() == null ? null : a.getStartDate().toString(),
            a.getEndDate() == null ? null : a.getEndDate().toString(),
            a.getPlace(),
            LocationSeqs.parse(a.getLocationSeqs()),
            a.getCapacity(),
            enrolled,
            state,
            com.sjtu.activity.domain.ActivityPolicy.of(a),
            a.getDescription()
        );
    }
}
