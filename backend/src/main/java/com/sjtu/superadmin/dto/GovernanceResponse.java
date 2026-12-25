package com.sjtu.superadmin.dto;

import com.sjtu.superadmin.domain.GovernanceFlag;
import com.sjtu.user.domain.Role;
import com.sjtu.user.domain.User;
import com.sjtu.user.domain.UserStatus;
import java.util.List;

public record GovernanceResponse(
    List<FlaggedUser> flaggedUsers,
    List<FlaggedContent> flaggedContent
) {

    public record FlaggedUser(
        String id,
        Long userId,
        String name,
        String email,
        String accountStatus,
        String reason,
        String status,
        boolean canDisable,
        boolean unlockAvailable
    ) {

        public static FlaggedUser from(GovernanceFlag flag) {
            return from(flag, null, false);
        }

        public static FlaggedUser from(
            GovernanceFlag flag,
            User user,
            boolean unlockAvailable
        ) {
            return new FlaggedUser(
                String.valueOf(flag.getId()),
                user == null ? flag.getSubjectId() : user.getId(),
                displayName(flag, user),
                user == null ? null : user.getEmail(),
                user == null ? null : user.getStatus().apiValue(),
                flag.getReason(),
                flag.getStatus().apiValue(),
                user != null && user.getRole() != Role.SUPERADMIN && user.getStatus() == UserStatus.ACTIVE,
                unlockAvailable
            );
        }

        private static String displayName(GovernanceFlag flag, User user) {
            if (flag.getSubjectLabel() != null && !flag.getSubjectLabel().isBlank()) return flag.getSubjectLabel();
            if (user != null && user.getName() != null && !user.getName().isBlank()) return user.getName();
            return user == null ? "#" + flag.getSubjectId() : user.getEmail();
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
