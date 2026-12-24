package com.sjtu.notification.controller;

import com.sjtu.auth.dto.OkResponse;
import com.sjtu.notification.dto.NotificationPageResponse;
import com.sjtu.notification.dto.UnreadCountResponse;
import com.sjtu.notification.service.NotificationService;
import com.sjtu.notification.service.NotificationStreamService;
import com.sjtu.support.security.AuthenticatedUser;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequestMapping("/api/account/notifications")
public class NotificationController {

    private final NotificationService notifications;
    private final NotificationStreamService streams;

    public NotificationController(NotificationService notifications, NotificationStreamService streams) {
        this.notifications = notifications;
        this.streams = streams;
    }

    @GetMapping("/stream")
    public SseEmitter stream(@AuthenticationPrincipal AuthenticatedUser currentUser) {
        return streams.subscribe(currentUser.id());
    }

    @GetMapping
    public NotificationPageResponse list(
        @AuthenticationPrincipal AuthenticatedUser currentUser,
        @RequestParam(required = false) Long beforeId,
        @RequestParam(defaultValue = "20") int limit,
        @RequestParam(defaultValue = "false") boolean unreadOnly
    ) {
        return notifications.list(currentUser, beforeId, limit, unreadOnly);
    }

    @GetMapping("/unread-count")
    public UnreadCountResponse unreadCount(@AuthenticationPrincipal AuthenticatedUser currentUser) {
        return notifications.unreadCount(currentUser);
    }

    @PutMapping("/{notificationId}/read")
    public OkResponse markRead(
        @AuthenticationPrincipal AuthenticatedUser currentUser,
        @PathVariable Long notificationId
    ) {
        return notifications.markRead(currentUser, notificationId);
    }

    @PutMapping("/read-all")
    public OkResponse markAllRead(@AuthenticationPrincipal AuthenticatedUser currentUser) {
        return notifications.markAllRead(currentUser);
    }
}
