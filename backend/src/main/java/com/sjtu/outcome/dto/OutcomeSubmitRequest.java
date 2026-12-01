package com.sjtu.outcome.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// 文件由 multipart 的 resource / cover 部分承载，这里只接收结构化元数据。
public record OutcomeSubmitRequest(
    @NotBlank(message = "请填写成果标题")
    @Size(max = 120, message = "成果标题不能超过 120 个字符")
    String title,
    @NotBlank(message = "请选择成果类型") String type,
    @Size(max = 2000, message = "成果说明不能超过 2000 个字符")
    String description,
    Long categoryId,
    @Size(max = 100000, message = "正文不能超过 100000 个字符") String content,
    @Size(max = 500, message = "链接不能超过 500 个字符") String url
) {
}
