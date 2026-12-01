package com.sjtu.activity.dto;

import jakarta.validation.constraints.NotBlank;
import java.util.List;

// 负责人创建 / 编辑活动请求。日期为 yyyy-MM-dd 字符串，解析与范围校验在 service 完成。
public record ActivitySaveRequest(
    @NotBlank(message = "请填写活动名称") String title,
    @NotBlank(message = "请填写开始日期") String date,
    String endDate,
    @NotBlank(message = "请填写活动地点") String place,
    Integer capacity,
    String description,
    List<Integer> locationSeqs,
    com.sjtu.activity.domain.ActivityPolicy policy
) {
}
