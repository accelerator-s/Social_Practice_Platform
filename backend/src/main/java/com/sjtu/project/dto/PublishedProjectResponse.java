package com.sjtu.project.dto;

import com.sjtu.project.domain.Project;
import java.util.List;

// 首页地图配置列表项，对齐 frontend/shared/data/seed/admin.json 的 PublishedProject。
public record PublishedProjectResponse(
    String id,
    String name,
    String owner,
    String province,
    List<Double> centroid,
    String summary,
    String text,
    boolean onHomepage,
    List<ProjectImage> images,
    ProjectDisplayConfig display
) {
    public static PublishedProjectResponse from(
        Project p,
        String ownerName,
        String text,
        List<ProjectImage> images
    ) {
        return new PublishedProjectResponse(
            String.valueOf(p.getId()),
            p.getName(),
            ownerName,
            p.getProvince(),
            centroid(p),
            p.getSummary(),
            text,
            p.isOnHomepage(),
            images,
            new ProjectDisplayConfig(
                p.getDisplayTitle(),
                p.getDisplaySummary(),
                p.getDisplayText(),
                p.getDisplayImageId()
            )
        );
    }

    private static List<Double> centroid(Project p) {
        if (p.getCentroidLng() == null || p.getCentroidLat() == null) return null;
        return List.of(p.getCentroidLng(), p.getCentroidLat());
    }
}
