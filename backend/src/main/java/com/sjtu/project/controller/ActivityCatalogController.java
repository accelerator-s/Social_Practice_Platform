package com.sjtu.project.controller;

import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

// 项目库按省份汇总热度用。活动（报名）模块尚未接入，先返回空列表。
@RestController
@RequestMapping("/api/activities")
public class ActivityCatalogController {

    @GetMapping
    public List<Map<String, Object>> list() {
        return List.of();
    }
}
