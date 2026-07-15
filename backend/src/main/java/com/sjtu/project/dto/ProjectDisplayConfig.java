package com.sjtu.project.dto;

import jakarta.validation.constraints.Size;

// 首页地图展示覆盖：管理员在项目原文基础上策展的标题/简介/正文与选图。
public record ProjectDisplayConfig(
    @Size(max = 120, message = "\u5c55\u793a\u6807\u9898\u8fc7\u957f")
    String title,

    @Size(max = 500, message = "\u5c55\u793a\u7b80\u4ecb\u8fc7\u957f")
    String summary,

    String text,

    @Size(max = 64, message = "\u5c55\u793a\u56fe\u7247 ID \u8fc7\u957f")
    String imageId
) {
}
