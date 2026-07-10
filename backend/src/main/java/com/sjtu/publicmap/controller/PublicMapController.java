package com.sjtu.publicmap.controller;

import com.sjtu.project.dto.LocationResponse;
import com.sjtu.project.service.ProjectCatalogService;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/public/map")
public class PublicMapController {

    private final ProjectCatalogService catalog;

    public PublicMapController(ProjectCatalogService catalog) {
        this.catalog = catalog;
    }

    @GetMapping("/locations")
    public List<LocationResponse> locations() {
        return catalog.listHomepage();
    }

    // 活动热度接入报名模块后再补，当前返回空列表。
    @GetMapping("/activities")
    public List<Map<String, Object>> activities() {
        return List.of();
    }
}
