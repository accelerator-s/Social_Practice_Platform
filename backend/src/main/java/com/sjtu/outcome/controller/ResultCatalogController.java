package com.sjtu.outcome.controller;

import com.sjtu.outcome.dto.ResultResponse;
import com.sjtu.outcome.service.ResultCatalogService;
import java.util.List;
import com.sjtu.outcome.service.ResultSearchService;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/results")
public class ResultCatalogController {

    private final ResultCatalogService catalog;

    private final ResultSearchService search;

    public ResultCatalogController(ResultCatalogService catalog, ResultSearchService search) {
        this.search = search;
        this.catalog = catalog;
    }

    @GetMapping("/search")
    public ResultSearchService.Page search(@RequestParam(defaultValue = "") String q,
            @RequestParam(defaultValue = "all") String type, @RequestParam(required = false) Long projectId,
            @RequestParam(defaultValue = "1") int page, @RequestParam(defaultValue = "6") int size,
            @RequestParam(defaultValue = "newest") String sort) {
        return search.search(q, type, projectId, page, size, sort);
    }

    @GetMapping
    public List<ResultResponse> list() {
        return catalog.listAll();
    }

    @GetMapping("/{id}")
    public ResultResponse detail(@PathVariable Long id) {
        return catalog.get(id);
    }
}
