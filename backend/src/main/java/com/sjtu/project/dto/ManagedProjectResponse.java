package com.sjtu.project.dto;

import com.sjtu.project.domain.Project;
import java.util.List;

// 项目管理列表项，对齐 frontend/shared/data/seed/admin.json 的 ManagedProject。
public record ManagedProjectResponse(
    String id,
    String name,
    String owner,
    List<ProjectLocationDto> locations,
    String status
) {
    public static ManagedProjectResponse from(Project p, List<ProjectLocationDto> locations, String ownerName) {
        return new ManagedProjectResponse(
            String.valueOf(p.getId()),
            p.getName(),
            ownerName,
            locations,
            p.getListingStatus().apiValue()
        );
    }
}
