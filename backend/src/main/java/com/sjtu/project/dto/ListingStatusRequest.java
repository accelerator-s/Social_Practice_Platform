package com.sjtu.project.dto;

import jakarta.validation.constraints.NotBlank;

// 上下架请求：status 取 online / offline。
public record ListingStatusRequest(
    @NotBlank(message = "\u8bf7\u9009\u62e9\u4e0a\u4e0b\u67b6\u72b6\u6001") String status
) {
}
