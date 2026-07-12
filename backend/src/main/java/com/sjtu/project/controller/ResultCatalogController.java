package com.sjtu.project.controller;

import com.sjtu.support.exception.BusinessException;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

// 公开成果库。成果模块尚未接入，列表先返回空，详情一律 404。
@RestController
@RequestMapping("/api/results")
public class ResultCatalogController {

    @GetMapping
    public List<Map<String, Object>> list() {
        return List.of();
    }

    @GetMapping("/{id}")
    public Map<String, Object> detail(@PathVariable String id) {
        throw new BusinessException(HttpStatus.NOT_FOUND, "RESULT_NOT_FOUND", "\u6210\u679c\u4e0d\u5b58\u5728");
    }
}
