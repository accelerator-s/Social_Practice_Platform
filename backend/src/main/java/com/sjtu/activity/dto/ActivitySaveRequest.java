package com.sjtu.activity.dto;

import jakarta.validation.constraints.NotBlank;

// 负责人创建 / 编辑活动请求。日期为 yyyy-MM-dd 字符串，解析与范围校验在 service 完成。
public record ActivitySaveRequest(
    @NotBlank(message = "\u8bf7\u586b\u5199\u6d3b\u52a8\u540d\u79f0") String title,
    @NotBlank(message = "\u8bf7\u586b\u5199\u5f00\u59cb\u65e5\u671f") String date,
    String endDate,
    @NotBlank(message = "\u8bf7\u586b\u5199\u6d3b\u52a8\u5730\u70b9") String place,
    Integer capacity,
    String description
) {
}
