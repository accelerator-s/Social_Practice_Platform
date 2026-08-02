package com.sjtu.project.dto;

import com.sjtu.project.domain.Project;
import java.util.List;

// 公开项目库 / 首页地图投影，对齐 frontend/shared/data/schema.js 的 Location。
public record LocationResponse(
    String id,
    String name,
    String province,
    Integer adcode,
    String city,
    Integer cityAdcode,
    List<Double> centroid,
    int category,
    String categoryName,
    String pencilColor,
    String paperColor,
    Double cameraRotationY,
    Double cameraRotationX,
    Double cameraElevation,
    boolean hasResults,
    boolean hasRegistration,
    boolean memberRecruitmentEnabled,
    String summary,
    String content,
    String cover
) {
    public static LocationResponse from(Project p, String content) {
        return new LocationResponse(
            String.valueOf(p.getId()),
            p.getName(),
            p.getProvince(),
            p.getAdcode(),
            p.getCity(),
            p.getCityAdcode(),
            centroid(p),
            p.getCategory(),
            p.getCategoryName(),
            p.getPencilColor(),
            p.getPaperColor(),
            p.getCameraRotationY(),
            p.getCameraRotationX(),
            p.getCameraElevation(),
            p.isHasResults(),
            p.isHasRegistration(),
            p.isMemberRecruitmentEnabled(),
            p.getSummary(),
            content,
            p.getCover()
        );
    }

    // 首页地图投影：套用管理员策展的展示覆盖（标题/简介/封面/正文）。
    public static LocationResponse curated(
        Project p,
        String content,
        String name,
        String summary,
        String cover
    ) {
        return new LocationResponse(
            String.valueOf(p.getId()),
            name,
            p.getProvince(),
            p.getAdcode(),
            p.getCity(),
            p.getCityAdcode(),
            centroid(p),
            p.getCategory(),
            p.getCategoryName(),
            p.getPencilColor(),
            p.getPaperColor(),
            p.getCameraRotationY(),
            p.getCameraRotationX(),
            p.getCameraElevation(),
            p.isHasResults(),
            p.isHasRegistration(),
            p.isMemberRecruitmentEnabled(),
            summary,
            content,
            cover
        );
    }

    private static List<Double> centroid(Project p) {
        if (p.getCentroidLng() == null || p.getCentroidLat() == null) return null;
        return List.of(p.getCentroidLng(), p.getCentroidLat());
    }
}
