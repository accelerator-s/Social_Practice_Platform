package com.sjtu.project.controller;

import com.sjtu.project.dto.LocationResponse;
import com.sjtu.project.service.ProjectCatalogService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/locations")
public class ProjectCatalogController {

    private final ProjectCatalogService catalog;

    public ProjectCatalogController(ProjectCatalogService catalog) {
        this.catalog = catalog;
    }

    @GetMapping
    public List<LocationResponse> list() {
        return catalog.listPublished();
    }

    @GetMapping("/{id}")
    public LocationResponse detail(@PathVariable Long id) {
        return catalog.getPublished(id);
    }
}
