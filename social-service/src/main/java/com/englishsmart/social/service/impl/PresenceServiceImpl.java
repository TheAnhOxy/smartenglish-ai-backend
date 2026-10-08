package com.englishsmart.social.service.impl;

import com.englishsmart.social.service.PresenceService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Service
@RequiredArgsConstructor
@Slf4j
public class PresenceServiceImpl implements PresenceService {

    private final SimpMessagingTemplate messagingTemplate;
    private final RedisTemplate<String, Object> redisTemplate;

    // Ngưỡng thời gian coi như offline nếu không có heartbeat: 40 giây
    private static final long TIMEOUT_SECONDS = 40;
    private static final String PRESENCE_KEY_PREFIX = "presence:user:";

    // Lưu trữ thời gian heartbeat cuối cùng của mỗi user: userId -> lastSeen Instant
    private final Map<Long, Instant> activeUsers = new ConcurrentHashMap<>();

    @Override
    public void heartbeat(Long userId) {
        if (userId == null || userId <= 0) return;
        boolean wasOnline = isUserOnline(userId);
        activeUsers.put(userId, Instant.now());

        // Đồng bộ trạng thái vào Redis với TTL 40s
        try {
            redisTemplate.opsForValue().set(PRESENCE_KEY_PREFIX + userId, "ONLINE", Duration.ofSeconds(TIMEOUT_SECONDS));
        } catch (Exception e) {
            log.debug("Không thể ghi Redis presence cho userId {}: {}", userId, e.getMessage());
        }

        // Nếu user vừa chuyển từ offline sang online, thông báo realtime ngay
        if (!wasOnline) {
            log.info("[Presence] User {} is now ONLINE", userId);
            broadcastPresenceEvent(userId, true);
        }
    }

    @Override
    public void setOffline(Long userId) {
        if (userId == null || userId <= 0) return;
        activeUsers.remove(userId);

        try {
            redisTemplate.delete(PRESENCE_KEY_PREFIX + userId);
        } catch (Exception e) {
            log.debug("Không thể xoá Redis presence cho userId {}: {}", userId, e.getMessage());
        }

        log.info("[Presence] User {} is now OFFLINE (explicit)", userId);
        broadcastPresenceEvent(userId, false);
    }

    @Override
    public boolean isUserOnline(Long userId) {
        if (userId == null) return false;
        Instant lastSeen = activeUsers.get(userId);
        if (lastSeen != null && Duration.between(lastSeen, Instant.now()).getSeconds() < TIMEOUT_SECONDS) {
            return true;
        }

        try {
            return Boolean.TRUE.equals(redisTemplate.hasKey(PRESENCE_KEY_PREFIX + userId));
        } catch (Exception e) {
            return false;
        }
    }

    @Override
    public Set<Long> getOnlineUserIds() {
        Instant now = Instant.now();
        Set<Long> onlineIds = new HashSet<>();
        for (Map.Entry<Long, Instant> entry : activeUsers.entrySet()) {
            if (Duration.between(entry.getValue(), now).getSeconds() < TIMEOUT_SECONDS) {
                onlineIds.add(entry.getKey());
            }
        }
        return Collections.unmodifiableSet(onlineIds);
    }

    // Quét định kỳ mỗi 10 giây để gỡ bỏ các user đã hết hạn heartbeat (offline do tắt app/mất mạng)
    @Scheduled(fixedRate = 10000)
    public void cleanupInactiveUsers() {
        Instant now = Instant.now();
        List<Long> expiredUsers = new ArrayList<>();

        for (Map.Entry<Long, Instant> entry : activeUsers.entrySet()) {
            if (Duration.between(entry.getValue(), now).getSeconds() >= TIMEOUT_SECONDS) {
                expiredUsers.add(entry.getKey());
            }
        }

        for (Long userId : expiredUsers) {
            activeUsers.remove(userId);
            log.info("[Presence] User {} timed out, marking OFFLINE", userId);
            broadcastPresenceEvent(userId, false);
        }
    }

    private void broadcastPresenceEvent(Long userId, boolean isOnline) {
        try {
            Map<String, Object> event = new HashMap<>();
            event.put("type", "PRESENCE_CHANGE");
            event.put("userId", userId);
            event.put("online", isOnline);
            event.put("onlineUserIds", getOnlineUserIds());
            event.put("timestamp", Instant.now().toString());

            messagingTemplate.convertAndSend("/topic/presence", event);
        } catch (Exception e) {
            log.warn("[Presence] Could not broadcast presence event: {}", e.getMessage());
        }
    }
}
