package com.sjtu.project.dto;

import jakarta.validation.constraints.Size;

// 首页地图展示覆盖：管理员在项目原文基础上策展的标题/简介/正文与选图。
public record ProjectDisplayConfig(
    @Size(max = 120, message = "展示标题过长")
    String title,

    @Size(max = 500, message = "展示简介过长")
    String summary,

    String text,

    @Size(max = 64, message = "展示图片 ID 过长")
    String imageId
) {
}
