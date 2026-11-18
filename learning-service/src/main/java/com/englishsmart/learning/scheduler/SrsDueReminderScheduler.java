package com.englishsmart.learning.scheduler;

import com.englishsmart.learning.publisher.LearningEventPublisher;
import com.englishsmart.learning.repository.SrsStateRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

/**
 * Mỗi ngày tìm học viên còn thẻ flashcard đến hạn ôn và phát sự kiện nhắc ôn tập.
 * notification-service nhận sự kiện, tạo thông báo trong ứng dụng và thông báo đẩy (Expo).
 * Giờ chạy cấu hình bằng smartenglish.srs.reminder.cron (mặc định 19:00 giờ Việt Nam).
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "smartenglish.srs.reminder.enabled", havingValue = "true", matchIfMissing = true)
public class SrsDueReminderScheduler {

    static final ZoneId VIETNAM = ZoneId.of("Asia/Ho_Chi_Minh");

    private final SrsStateRepository srsStateRepository;
    private final LearningEventPublisher learningEventPublisher;
    private final Clock clock = Clock.system(VIETNAM);

    @Scheduled(cron = "${smartenglish.srs.reminder.cron:0 0 19 * * *}", zone = "Asia/Ho_Chi_Minh")
    public void remindDueCards() {
        remindDueCards(LocalDate.now(clock));
    }

    /** Tách riêng để kiểm thử với ngày cố định. Trả về số học viên được nhắc. */
    public int remindDueCards(LocalDate today) {
        List<Object[]> rows;
        try {
            rows = srsStateRepository.countDueCardsByUser(today);
        } catch (Exception e) {
            log.warn("Không đếm được thẻ đến hạn ôn: {}", e.getMessage());
            return 0;
        }
        int reminded = 0;
        for (Object[] row : rows) {
            if (row == null || row.length < 2 || row[0] == null || row[1] == null) continue;
            long userId = ((Number) row[0]).longValue();
            long due = ((Number) row[1]).longValue();
            if (userId <= 0 || due <= 0) continue;
            learningEventPublisher.publishSrsDueReminder(userId, due, today);
            reminded++;
        }
        log.info("Nhắc ôn flashcard ngày {}: {} học viên có thẻ đến hạn", today, reminded);
        return reminded;
    }
}
