package com.sjtu.outcome.dto;

import jakarta.validation.constraints.NotBlank;

// 负责人提交成果。type 取值 image / video / article，链接格式在 service 校验。
public record OutcomeSubmitRequest(
    @NotBlank(message = "请填写成果标题") String title,
    @NotBlank(message = "请选择成果类型") String type,
    @NotBlank(message = "请填写资源链接") String url,
    String cover,
    String description
) {
}
