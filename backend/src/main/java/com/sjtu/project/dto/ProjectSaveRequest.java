package com.sjtu.project.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;

// 创建 / 编辑项目请求，对齐 frontend/shared/data/my-projects.js 的 saveMyProject 校验：名称与简介必填。
public record ProjectSaveRequest(
    @NotBlank(message = "\u8bf7\u586b\u5199\u9879\u76ee\u540d\u79f0")
    @Size(max = 120, message = "\u9879\u76ee\u540d\u79f0\u8fc7\u957f")
    String name,

    @NotBlank(message = "\u8bf7\u586b\u5199\u9879\u76ee\u7b80\u4ecb")
    @Size(max = 500, message = "\u9879\u76ee\u7b80\u4ecb\u8fc7\u957f")
    String summary,

    @Size(max = 60, message = "\u7701\u4efd\u540d\u79f0\u8fc7\u957f")
    String province,

    Integer adcode,

    @Size(max = 60, message = "\u57ce\u5e02\u540d\u79f0\u8fc7\u957f")
    String city,

    Integer cityAdcode,
    List<Double> centroid,
    Integer category,

    @Size(max = 16, message = "\u94c5\u7b14\u989c\u8272\u503c\u8fc7\u957f")
    String pencilColor,

    @Size(max = 16, message = "\u7eb8\u5f20\u989c\u8272\u503c\u8fc7\u957f")
    String paperColor,

    Double cameraRotationY,
    Double cameraRotationX,
    Double cameraElevation,

    @Size(max = 300, message = "\u5c01\u9762\u5730\u5740\u8fc7\u957f")
    String cover,

    List<Object> content,

    @Size(max = 120, message = "\u5b66\u6821\u540d\u79f0\u8fc7\u957f")
    String school,

    List<Object> members,
    List<Object> schedule,
    List<String> outcomesPlan,
    Boolean hasRegistration,
    Boolean hasResults
) {
}
