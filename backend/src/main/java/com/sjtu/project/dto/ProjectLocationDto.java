package com.sjtu.project.dto;

import com.sjtu.project.domain.ProjectLocation;
import java.util.List;

// 项目地点的统一出参投影，centroid 为 [lng, lat]。
public record ProjectLocationDto(
    String province,
    Integer adcode,
    String city,
    Integer cityAdcode,
    String address,
    String image,
    List<Double> centroid
) {
    public static ProjectLocationDto from(ProjectLocation location) {
        return new ProjectLocationDto(
            location.getProvince(),
            location.getAdcode(),
            location.getCity(),
            location.getCityAdcode(),
            location.getAddress(),
            location.getImage(),
            List.of(location.getLng(), location.getLat())
        );
    }

    public static List<ProjectLocationDto> list(List<ProjectLocation> locations) {
        if (locations == null) return List.of();
        return locations.stream().map(ProjectLocationDto::from).toList();
    }
}
