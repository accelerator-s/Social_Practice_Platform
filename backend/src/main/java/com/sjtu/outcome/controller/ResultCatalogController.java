package com.sjtu.outcome.controller;

import com.sjtu.outcome.dto.ResultResponse;
import com.sjtu.outcome.service.ResultCatalogService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/results")
public class ResultCatalogController {

    private final ResultCatalogService catalog;

    public ResultCatalogController(ResultCatalogService catalog) {
        this.catalog = catalog;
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
