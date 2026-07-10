package com.sjtu.project.dto;

// 首页地图展示覆盖：管理员在项目原文基础上策展的标题/简介/正文与选图。
public record ProjectDisplayConfig(String title, String summary, String text, String imageId) {
}
