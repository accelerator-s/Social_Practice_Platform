package com.sjtu.project.dto;

import jakarta.validation.constraints.NotBlank;

// 上下架请求：status 取 online / offline。
public record ListingStatusRequest(
    @NotBlank(message = "请选择上下架状态") String status
) {
}
