package com.sjtu.notification.service;

import com.sjtu.notification.domain.NotificationType;
import com.sjtu.support.security.PermissionCatalog;
import com.sjtu.user.domain.Role;
import com.sjtu.user.domain.User;
import com.sjtu.user.domain.UserStatus;
import com.sjtu.user.repository.UserRepository;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;

// 待审核事件按权限点找当前可处理的管理员，避免把通知发给没有审核权限的账号。
// 去重键带接收人，同一事件只给每个管理员建一条通知。
@Service
public class ReviewerNotificationService {

    private static final List<Role> REVIEWER_ROLES = List.of(Role.ADMIN, Role.SUPERADMIN);

    private final NotificationService notifications;
    private final UserRepository users;

    public ReviewerNotificationService(NotificationService notifications, UserRepository users) {
        this.notifications = notifications;
        this.users = users;
    }

    public void notifyReviewers(
        String permissionKey,
        NotificationType type,
        String templateKey,
        Map<String, ?> params,
        String resourceType,
        Object resourceId,
        String dedupeBase
    ) {
        for (Role role : REVIEWER_ROLES) {
            if (!PermissionCatalog.forRole(role).contains(permissionKey)) continue;
            for (User reviewer : users.findByRoleOrderByIdAsc(role)) {
                if (reviewer.getStatus() != UserStatus.ACTIVE || !reviewer.isEmailVerified()) continue;
                notifications.create(
                    reviewer.getId(),
                    type,
                    templateKey,
                    params,
                    resourceType,
                    resourceId,
                    dedupeBase + ":" + reviewer.getId()
                );
            }
        }
    }
}
