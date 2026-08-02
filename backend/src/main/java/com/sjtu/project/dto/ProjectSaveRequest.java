package com.sjtu.project.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;

// 项目申报材料请求。草稿允许不完整，送审时由 submit 统一校验完整性。
public record ProjectSaveRequest(
    @NotBlank(message = "请填写项目名称")
    @Size(max = 120, message = "项目名称过长")
    String name,

    @Size(max = 500, message = "项目简介过长")
    String summary,

    @Size(max = 60, message = "省份名称过长")
    String province,

    Integer adcode,

    @Size(max = 60, message = "城市名称过长")
    String city,

    Integer cityAdcode,
    List<Double> centroid,
    Integer category,

    @Size(max = 60, message = "自定义分类名称过长")
    String categoryName,

    @Size(max = 100000, message = "项目正文过长")
    String content,

    @Size(max = 120, message = "学校名称过长")
    String school,

    List<Object> schedule,
    List<String> outcomesPlan
) {
}
