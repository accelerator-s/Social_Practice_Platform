package com.sjtu.activity.controller;

import com.sjtu.activity.dto.ActivityResponse;
import com.sjtu.activity.service.ActivityCatalogService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

// 项目详情页的活动列表，挂在 /api/locations 下与项目目录同源。
@RestController
@RequestMapping("/api/locations")
public class ProjectActivityCatalogController {

    private final ActivityCatalogService catalog;

    public ProjectActivityCatalogController(ActivityCatalogService catalog) {
        this.catalog = catalog;
    }

    @GetMapping("/{id}/activities")
    public List<ActivityResponse> list(@PathVariable Long id) {
        return catalog.listForProject(id);
    }
}
