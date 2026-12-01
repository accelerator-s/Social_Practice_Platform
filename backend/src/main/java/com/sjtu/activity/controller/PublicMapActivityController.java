package com.sjtu.activity.controller;

import com.sjtu.activity.dto.PublicMapActivityResponse;
import com.sjtu.activity.service.ActivityCatalogService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

// 首页 3D 地图的活动热度数据，免登录。
@RestController
@RequestMapping("/api/public/map")
public class PublicMapActivityController {

    private final ActivityCatalogService catalog;

    public PublicMapActivityController(ActivityCatalogService catalog) {
        this.catalog = catalog;
    }

    @GetMapping("/activities")
    public List<PublicMapActivityResponse> activities() {
        return catalog.listForPublicMap();
    }
}
