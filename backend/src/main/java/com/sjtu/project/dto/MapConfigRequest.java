package com.sjtu.project.dto;

import jakarta.validation.Valid;

// 首页地图策展保存：是否上图 + 展示覆盖字段。
public record MapConfigRequest(
    boolean onHomepage,
    @Valid ProjectDisplayConfig display
) {
}
