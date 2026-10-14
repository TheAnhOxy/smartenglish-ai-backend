package com.englishsmart.notification.dispatcher;

import org.springframework.stereotype.Component;

import java.time.OffsetDateTime;
import java.util.concurrent.ThreadLocalRandom;

@Component
public class RetryPolicy {

    public static final int MAX_ATTEMPTS = 3;
    private static final int BASE_DELAY_SECONDS = 5;
    private static final int MAX_DELAY_SECONDS = 1800; // 30 phút

    /**
     * Tính toán thời điểm retry tiếp theo theo Exponential Backoff có Jitter
     */
    public OffsetDateTime calculateNextRetry(int currentAttempt) {
        // backoff = 5 * (2 ^ (currentAttempt - 1))
        long backoff = (long) BASE_DELAY_SECONDS * (1L << Math.max(0, currentAttempt - 1));
        long jitter = ThreadLocalRandom.current().nextLong(1, 4); // 1-3s jitter chống thundering herd
        long totalDelay = Math.min(backoff + jitter, MAX_DELAY_SECONDS);

        return OffsetDateTime.now().plusSeconds(totalDelay);
    }

    public boolean canRetry(int currentAttempt) {
        return currentAttempt < MAX_ATTEMPTS;
    }

    /**
     * Khử trùng thông báo lỗi, loại bỏ mật khẩu hoặc thông tin nhạy cảm
     */
    public String sanitizeErrorMessage(Throwable t) {
        if (t == null) return "Unknown error";
        String msg = t.getMessage() != null ? t.getMessage() : t.getClass().getSimpleName();

        // Xóa thông tin mật khẩu nếu xuất hiện
        String sanitized = msg.replaceAll("(?i)(password|secret|token|apikey|credential)=[^\\s&;,]+", "$1=***");
        return sanitized.length() > 500 ? sanitized.substring(0, 500) : sanitized;
    }
}
