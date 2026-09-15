package com.sjtu.activity.dto;

import com.sjtu.activity.domain.Activity;
import com.sjtu.activity.domain.LocationSeqs;
import java.util.List;

// 首页地图热度用的精简活动投影，不暴露名额与描述。
public record PublicMapActivityResponse(
    String id,
    String projectId,
    String title,
    String date,
    String endDate,
    String place,
    List<Integer> locationSeqs
) {
    public static PublicMapActivityResponse from(Activity a) {
        return new PublicMapActivityResponse(
            String.valueOf(a.getId()),
            String.valueOf(a.getProjectId()),
            a.getTitle(),
            a.getStartDate() == null ? null : a.getStartDate().toString(),
            a.getEndDate() == null ? null : a.getEndDate().toString(),
            a.getPlace(),
            LocationSeqs.parse(a.getLocationSeqs())
        );
    }
}
