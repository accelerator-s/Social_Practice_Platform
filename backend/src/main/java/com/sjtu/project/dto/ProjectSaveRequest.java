package com.sjtu.project.dto;

import jakarta.validation.constraints.NotBlank;
import java.util.List;

// 创建 / 编辑项目请求，对齐 frontend/shared/data/my-projects.js 的 saveMyProject 校验：名称与简介必填。
public record ProjectSaveRequest(
    @NotBlank(message = "\u8bf7\u586b\u5199\u9879\u76ee\u540d\u79f0") String name,
    @NotBlank(message = "\u8bf7\u586b\u5199\u9879\u76ee\u7b80\u4ecb") String summary,
    String province,
    Integer adcode,
    String city,
    Integer cityAdcode,
    List<Double> centroid,
    Integer category,
    String pencilColor,
    String paperColor,
    Double cameraRotationY,
    Double cameraRotationX,
    Double cameraElevation,
    String cover,
    List<Object> content,
    String school,
    List<Object> members,
    List<Object> schedule,
    List<String> outcomesPlan,
    Boolean hasRegistration,
    Boolean hasResults
) {
}
