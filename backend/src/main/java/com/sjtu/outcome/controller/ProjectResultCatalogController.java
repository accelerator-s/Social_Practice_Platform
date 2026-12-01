package com.sjtu.outcome.controller;

import com.sjtu.outcome.dto.ResultResponse;
import com.sjtu.outcome.service.ResultCatalogService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

// 项目详情页的成果列表，挂在 /api/locations 下与项目目录同源。
@RestController
@RequestMapping("/api/locations")
public class ProjectResultCatalogController {

    private final ResultCatalogService catalog;

    public ProjectResultCatalogController(ResultCatalogService catalog) {
        this.catalog = catalog;
    }

    @GetMapping("/{id}/results")
    public List<ResultResponse> list(@PathVariable Long id) {
        return catalog.listForProject(id);
    }
}
