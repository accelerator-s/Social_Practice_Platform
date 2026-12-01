package com.sjtu.project.dto;

import com.sjtu.project.domain.Project;
import java.util.List;

// 首页地图配置列表项，对齐 frontend/shared/data/seed/admin.json 的 PublishedProject。
public record PublishedProjectResponse(
    String id,
    String name,
    String owner,
    List<ProjectLocationDto> locations,
    String summary,
    String text,
    boolean onHomepage,
    List<ProjectImage> images,
    ProjectDisplayConfig display
) {
    public static PublishedProjectResponse from(
        Project p,
        List<ProjectLocationDto> locations,
        String ownerName,
        String text,
        List<ProjectImage> images
    ) {
        return new PublishedProjectResponse(
            String.valueOf(p.getId()),
            p.getName(),
            ownerName,
            locations,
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
}
