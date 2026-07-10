package com.sjtu.project.domain;

import com.sjtu.support.exception.BusinessException;
import org.springframework.http.HttpStatus;

// 已发布项目的上下架状态：ONLINE 在项目库与首页可见，OFFLINE 下架隐藏。
public enum ProjectListingStatus {
    ONLINE("online"),
    OFFLINE("offline");

    private final String apiValue;

    ProjectListingStatus(String apiValue) {
        this.apiValue = apiValue;
    }

    public String apiValue() {
        return apiValue;
    }

    public static ProjectListingStatus fromApiValue(String value) {
        String normalized = value == null ? "" : value.trim().toLowerCase();
        for (ProjectListingStatus status : values()) {
            if (status.apiValue.equals(normalized)) return status;
        }
        throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_LISTING_STATUS", "\u65e0\u6548\u7684\u4e0a\u4e0b\u67b6\u72b6\u6001");
    }
}
