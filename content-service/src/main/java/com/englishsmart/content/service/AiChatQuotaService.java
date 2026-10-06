package com.englishsmart.content.service;

import com.englishsmart.content.dto.response.AiChatQuotaDTO;
import com.englishsmart.content.exception.InvalidDataException;
import com.englishsmart.content.security.AiChatIdentity;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

@Service
@RequiredArgsConstructor
@Slf4j
public class AiChatQuotaService {
    private static final ZoneId VIETNAM_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    private final StringRedisTemplate stringRedisTemplate;
    private final RestTemplate restTemplate;
    private final Map<String, AtomicInteger> localFallback = new ConcurrentHashMap<>();

    @Value("${payment.service-url:http://localhost:8085}")
    private String paymentServiceUrl;
    @Value("${ai-chat.quota.admin-daily:500}")
    private int adminDailyLimit;
    @Value("${ai-chat.quota.teacher-default-daily:15}")
    private int teacherDefaultDailyLimit;
    @Value("${ai-chat.quota.requests-per-minute:10}")
    private int requestsPerMinute;

    public AiChatQuotaDTO reserve(AiChatIdentity identity) {
        ZonedDateTime now = ZonedDateTime.now(VIETNAM_ZONE);
        String minuteKey = "ai:chat:minute:" + identity.userId() + ":" + now.format(DateTimeFormatter.ofPattern("yyyyMMddHHmm"));
        long minuteCount = increment(minuteKey, Duration.ofMinutes(2));
        if (minuteCount > requestsPerMinute) {
            throw new InvalidDataException("Bạn gửi yêu cầu quá nhanh. Vui lòng đợi khoảng một phút rồi thử lại");
        }

        int limit = resolveDailyLimit(identity);
        String dailyKey = dailyKey(identity.userId(), now.toLocalDate());
        long used = increment(dailyKey, durationUntilTomorrow(now));
        if (used > limit) {
            decrement(dailyKey);
            throw new InvalidDataException("Bạn đã dùng hết " + limit + " lượt Teacher Cáo hôm nay. Hạn mức sẽ được làm mới lúc 00:00");
        }
        return quota((int) used, limit, now);
    }

    public void release(AiChatIdentity identity) {
        decrement(dailyKey(identity.userId(), LocalDate.now(VIETNAM_ZONE)));
    }

    public AiChatQuotaDTO current(AiChatIdentity identity) {
        ZonedDateTime now = ZonedDateTime.now(VIETNAM_ZONE);
        int limit = resolveDailyLimit(identity);
        int used = getValue(dailyKey(identity.userId(), now.toLocalDate()));
        return quota(used, limit, now);
    }

    private int resolveDailyLimit(AiChatIdentity identity) {
        if (identity.isAdmin()) return adminDailyLimit;

        String limitKey = "ai:chat:limit:" + identity.userId();
        try {
            String cached = stringRedisTemplate.opsForValue().get(limitKey);
            if (cached != null) return Integer.parseInt(cached);
        } catch (Exception e) {
            log.debug("Không đọc được cache quota AI: {}", e.getMessage());
        }

        int resolved = teacherDefaultDailyLimit;
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> response = restTemplate.getForObject(
                    paymentServiceUrl + "/payment/teacher/quota?teacherId=" + identity.userId(), Map.class);
            Object dataObject = response != null ? response.get("data") : null;
            if (dataObject instanceof Map<?, ?> data) {
                Object raw = data.get("dailyAiChat");
                if (raw instanceof Number number && number.intValue() > 0) {
                    resolved = number.intValue();
                }
            }
        } catch (Exception e) {
            log.warn("Không lấy được quota AI từ payment-service cho userId={}: {}", identity.userId(), e.getMessage());
        }

        try {
            stringRedisTemplate.opsForValue().set(limitKey, String.valueOf(resolved), Duration.ofMinutes(15));
        } catch (Exception ignored) {
            // Redis lỗi vẫn dùng quota đã resolve trong request hiện tại.
        }
        return resolved;
    }

    private long increment(String key, Duration ttl) {
        try {
            Long value = stringRedisTemplate.opsForValue().increment(key);
            if (value != null && value == 1L) stringRedisTemplate.expire(key, ttl);
            return value != null ? value : 0L;
        } catch (Exception e) {
            log.warn("Redis không khả dụng cho AI quota, dùng bộ đếm cục bộ: {}", e.getMessage());
            return localFallback.computeIfAbsent(key, ignored -> new AtomicInteger()).incrementAndGet();
        }
    }

    private void decrement(String key) {
        try {
            stringRedisTemplate.opsForValue().decrement(key);
        } catch (Exception e) {
            AtomicInteger counter = localFallback.get(key);
            if (counter != null) counter.updateAndGet(value -> Math.max(0, value - 1));
        }
    }

    private int getValue(String key) {
        try {
            String raw = stringRedisTemplate.opsForValue().get(key);
            return raw != null ? Integer.parseInt(raw) : 0;
        } catch (Exception e) {
            AtomicInteger value = localFallback.get(key);
            return value != null ? value.get() : 0;
        }
    }

    private String dailyKey(Long userId, LocalDate date) {
        return "ai:chat:daily:" + userId + ":" + date;
    }

    private Duration durationUntilTomorrow(ZonedDateTime now) {
        return Duration.between(now, now.toLocalDate().plusDays(1).atStartOfDay(VIETNAM_ZONE)).plusMinutes(5);
    }

    private AiChatQuotaDTO quota(int used, int limit, ZonedDateTime now) {
        return AiChatQuotaDTO.builder()
                .used(used)
                .limit(limit)
                .remaining(Math.max(0, limit - used))
                .resetAt(now.toLocalDate().plusDays(1).atStartOfDay(VIETNAM_ZONE).toOffsetDateTime().toString())
                .build();
    }
}
