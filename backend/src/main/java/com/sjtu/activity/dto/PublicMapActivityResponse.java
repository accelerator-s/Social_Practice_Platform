package com.sjtu.activity.dto;

import com.sjtu.activity.domain.Activity;

// 首页地图热度用的精简活动投影，不暴露名额与描述。
public record PublicMapActivityResponse(
    String id,
    String locationId,
    String title,
    String date,
    String endDate,
    String place
) {
    public static PublicMapActivityResponse from(Activity a) {
        return new PublicMapActivityResponse(
            String.valueOf(a.getId()),
            String.valueOf(a.getProjectId()),
            a.getTitle(),
            a.getStartDate() == null ? null : a.getStartDate().toString(),
            a.getEndDate() == null ? null : a.getEndDate().toString(),
            a.getPlace()
        );
    }
}
