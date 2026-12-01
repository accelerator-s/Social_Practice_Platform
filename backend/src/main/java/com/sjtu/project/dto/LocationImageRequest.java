package com.sjtu.project.dto;

import jakarta.validation.constraints.NotBlank;

// 管理员从项目图池挑选地点展示图。
public record LocationImageRequest(
    @NotBlank(message = "请选择图片") String imageId
) {
}
