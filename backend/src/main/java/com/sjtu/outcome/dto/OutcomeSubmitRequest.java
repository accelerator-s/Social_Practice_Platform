package com.sjtu.outcome.dto;

import jakarta.validation.constraints.NotBlank;

// 负责人提交成果。type 取值 image / video / article，链接格式在 service 校验。
public record OutcomeSubmitRequest(
    @NotBlank(message = "\u8bf7\u586b\u5199\u6210\u679c\u6807\u9898") String title,
    @NotBlank(message = "\u8bf7\u9009\u62e9\u6210\u679c\u7c7b\u578b") String type,
    @NotBlank(message = "\u8bf7\u586b\u5199\u8d44\u6e90\u94fe\u63a5") String url,
    String cover,
    String description
) {
}
