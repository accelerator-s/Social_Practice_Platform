package com.sjtu.superadmin.dto;

import com.sjtu.superadmin.domain.GovernanceFlag;
import java.util.List;

public record GovernanceResponse(
    List<FlaggedUser> flaggedUsers,
    List<FlaggedContent> flaggedContent
) {

    public record FlaggedUser(String id, String name, String reason, String status) {

        public static FlaggedUser from(GovernanceFlag flag) {
            return new FlaggedUser(
                String.valueOf(flag.getId()),
                flag.getSubjectLabel(),
                flag.getReason(),
                flag.getStatus().apiValue()
            );
        }
    }

    public record FlaggedContent(String id, String title, String project, String reason, String status) {

        public static FlaggedContent from(GovernanceFlag flag) {
            return new FlaggedContent(
                String.valueOf(flag.getId()),
                flag.getSubjectLabel(),
                flag.getContextLabel(),
                flag.getReason(),
                flag.getStatus().apiValue()
            );
        }
    }
}
