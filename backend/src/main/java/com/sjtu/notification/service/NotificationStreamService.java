package com.sjtu.notification.service;

import java.io.IOException;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

// 通知实时推送连接管理：同一用户可同时开多个标签页。
// 推送只发“有更新”信号，具体通知列表仍由前端重新拉取，避免在事务提交前推送不一致的数据。
@Service
public class NotificationStreamService {

    private final Map<Long, Set<SseEmitter>> subscribers = new ConcurrentHashMap<>();

    public SseEmitter subscribe(Long userId) {
        SseEmitter emitter = new SseEmitter(0L);
        subscribers.computeIfAbsent(userId, key -> ConcurrentHashMap.newKeySet()).add(emitter);
        Runnable cleanup = () -> remove(userId, emitter);
        emitter.onCompletion(cleanup);
        emitter.onTimeout(cleanup);
        emitter.onError(error -> cleanup.run());
        try {
            send(emitter, "connected", "ok");
        } catch (IOException | IllegalStateException exception) {
            cleanup.run();
        }
        return emitter;
    }

    public void notifyUser(Long userId) {
        if (userId == null) return;
        Set<SseEmitter> emitters = subscribers.get(userId);
        if (emitters == null) return;
        for (SseEmitter emitter : emitters) {
            try {
                send(emitter, "notification", "new");
            } catch (IOException | IllegalStateException exception) {
                remove(userId, emitter);
            }
        }
    }

    private void send(SseEmitter emitter, String event, String data) throws IOException {
        // 同一用户通知可能来自不同请求线程，串行写同一个连接。
        synchronized (emitter) {
            emitter.send(SseEmitter.event().name(event).data(data));
        }
    }

    private void remove(Long userId, SseEmitter emitter) {
        Set<SseEmitter> emitters = subscribers.get(userId);
        if (emitters == null) return;
        emitters.remove(emitter);
        if (emitters.isEmpty()) subscribers.remove(userId, emitters);
    }
}
