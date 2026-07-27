package com.sjtu.project.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// 审核裁决请求，对齐 frontend/shared/data/review.js 的 submitReviewDecision。
// decision 取值 approved / rejected；驳回时 note 必填（由 service 校验）。
public record ReviewDecisionRequest(
    @NotBlank(message = "请选择审核结果") String decision,
    @Size(max = 500, message = "审核意见不能超过 500 字") String note
) {
}
