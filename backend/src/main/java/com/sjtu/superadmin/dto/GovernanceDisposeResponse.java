package com.sjtu.superadmin.dto;

import com.sjtu.superadmin.domain.GovernanceFlag;

public record GovernanceDisposeResponse(String id, String type, String status) {

    public static GovernanceDisposeResponse from(GovernanceFlag flag) {
        return new GovernanceDisposeResponse(
            String.valueOf(flag.getId()),
            flag.getSubjectType().apiValue(),
            flag.getStatus().apiValue()
        );
    }
}
