package com.englishsmart.notification.dispatcher.sse;

import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

@Component
@Slf4j
public class SseEmitterRegistry {

    private static final long SSE_TIMEOUT_MS = 30 * 60 * 1000L; // 30 phút

    // Map: userId -> Danh sách các kết nối tab/trình duyệt của user đó
    private final ConcurrentHashMap<Long, CopyOnWriteArrayList<SseEmitter>> userEmitters = new ConcurrentHashMap<>();

    /**
     * Tạo và đăng ký một SseEmitter mới cho người dùng
     */
    public SseEmitter register(Long userId) {
        SseEmitter emitter = new SseEmitter(SSE_TIMEOUT_MS);

        userEmitters.computeIfAbsent(userId, k -> new CopyOnWriteArrayList<>()).add(emitter);
        log.info("Khởi tạo kết nối SSE cho user {}. Tổng kết nối active của user: {}",
                userId, userEmitters.get(userId).size());

        emitter.onCompletion(() -> removeEmitter(userId, emitter, "hoàn tất"));
        emitter.onTimeout(() -> {
            removeEmitter(userId, emitter, "timeout");
            emitter.complete();
        });
        emitter.onError((ex) -> removeEmitter(userId, emitter, "lỗi mạng: " + ex.getMessage()));

        // Gửi event connected chào mừng xác nhận kết nối thành công
        try {
            emitter.send(SseEmitter.event()
                    .name("CONNECTED")
                    .data(Map.of(
                            "message", "Kết nối Realtime SSE SmartEnglish thành công",
                            "userId", userId,
                            "timestamp", System.currentTimeMillis()
                    )));
        } catch (IOException e) {
            log.warn("Không thể gửi event CONNECTED cho user {}: {}", userId, e.getMessage());
            removeEmitter(userId, emitter, "lỗi handshake");
        }

        return emitter;
    }

    /**
     * Kiểm tra user hiện có tab web nào đang online kết nối SSE không
     */
    public boolean isUserConnected(Long userId) {
        List<SseEmitter> list = userEmitters.get(userId);
        return list != null && !list.isEmpty();
    }

    /**
     * Gửi sự kiện realtime tới tất cả các tab trình duyệt đang mở của một user
     */
    public boolean sendToUser(Long userId, String eventName, Object data) {
        List<SseEmitter> emitters = userEmitters.get(userId);
        if (emitters == null || emitters.isEmpty()) {
            return false;
        }

        boolean atLeastOneSent = false;
        for (SseEmitter emitter : emitters) {
            try {
                emitter.send(SseEmitter.event()
                        .name(eventName)
                        .data(data));
                atLeastOneSent = true;
            } catch (Exception e) {
                log.debug("Lỗi khi bắn SSE tới user {}: {}. Loại bỏ emitter lỗi.", userId, e.getMessage());
                removeEmitter(userId, emitter, "lỗi gửi dữ liệu");
            }
        }
        return atLeastOneSent;
    }

    /**
     * Phát sóng broadcast tới tất cả người dùng đang online (dành cho bảo trì, sự kiện toàn hệ thống)
     */
    public void broadcast(String eventName, Object data) {
        userEmitters.forEach((userId, emitters) -> sendToUser(userId, eventName, data));
    }

    /**
     * Heartbeat định kỳ mỗi 25s gửi ping giữ kết nối chống timeout qua Gateway/Nginx
     */
    @Scheduled(fixedDelay = 25000)
    public void sendHeartbeat() {
        if (userEmitters.isEmpty()) {
            return;
        }

        userEmitters.forEach((userId, emitters) -> {
            for (SseEmitter emitter : emitters) {
                try {
                    emitter.send(SseEmitter.event()
                            .comment("ping"));
                } catch (Exception e) {
                    removeEmitter(userId, emitter, "timeout heartbeat");
                }
            }
        });
    }

    private void removeEmitter(Long userId, SseEmitter emitter, String reason) {
        List<SseEmitter> list = userEmitters.get(userId);
        if (list != null) {
            list.remove(emitter);
            if (list.isEmpty()) {
                userEmitters.remove(userId);
                log.info("User {} đã ngắt toàn bộ kết nối SSE ({})", userId, reason);
            } else {
                log.debug("Đã gỡ 1 kết nối SSE của user {} ({}), còn lại {}", userId, reason, list.size());
            }
        }
    }
}
