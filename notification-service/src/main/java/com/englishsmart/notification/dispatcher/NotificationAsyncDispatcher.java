package com.englishsmart.notification.dispatcher;

import com.englishsmart.notification.dispatcher.worker.ChannelDeliveryWorker;
import com.englishsmart.notification.entity.DeliveryAttempt;
import com.englishsmart.notification.entity.NotificationEvent;
import com.englishsmart.notification.enums.DeliveryStatus;
import com.englishsmart.notification.enums.NotificationChannel;
import com.englishsmart.notification.repository.DeliveryAttemptRepository;
import com.englishsmart.notification.repository.NotificationEventRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
@Slf4j
public class NotificationAsyncDispatcher {

    private final DeliveryAttemptRepository deliveryRepository;
    private final NotificationEventRepository eventRepository;
    private final RetryPolicy retryPolicy;
    private final Map<NotificationChannel, ChannelDeliveryWorker> workers = new EnumMap<>(NotificationChannel.class);

    public NotificationAsyncDispatcher(
            DeliveryAttemptRepository deliveryRepository,
            NotificationEventRepository eventRepository,
            RetryPolicy retryPolicy,
            List<ChannelDeliveryWorker> workerList
    ) {
        this.deliveryRepository = deliveryRepository;
        this.eventRepository = eventRepository;
        this.retryPolicy = retryPolicy;
        for (ChannelDeliveryWorker w : workerList) {
            this.workers.put(w.getChannel(), w);
        }
    }

    /**
     * Dispatcher quét định kỳ các attempts ở trạng thái QUEUED và phân phối theo kênh
     */
    // Chu kỳ quét chỉnh qua ENV NOTIFICATION_DISPATCHER_POLL_MS (mặc định 5s như cũ).
    // Thông báo mới được gửi ngay bởi ImmediateDispatchTrigger, vòng quét chỉ để gửi lại / dự phòng.
    @Scheduled(fixedDelayString = "${notification.dispatcher.poll-ms:5000}")
    @Transactional
    public void dispatchPendingAttempts() {
        OffsetDateTime now = OffsetDateTime.now();
        List<DeliveryAttempt> batch = deliveryRepository.findBatchForProcessing(now, 20);

        if (batch.isEmpty()) {
            return;
        }

        log.info("Dispatcher tìm thấy {} công việc QUEUED cần xử lý.", batch.size());

        for (DeliveryAttempt attempt : batch) {
            attempt.setStatus(DeliveryStatus.PROCESSING);
            deliveryRepository.save(attempt);

            Optional<NotificationEvent> eventOpt = eventRepository.findByEventId(attempt.getEventId());
            if (eventOpt.isEmpty()) {
                log.warn("Không tìm thấy NotificationEvent cho eventId: {}. Đánh dấu FAILED.", attempt.getEventId());
                attempt.setStatus(DeliveryStatus.FAILED);
                attempt.setLastErrorCode("EVENT_NOT_FOUND");
                attempt.setLastErrorMessage("Canonical NotificationEvent không tồn tại.");
                deliveryRepository.save(attempt);
                continue;
            }

            NotificationEvent event = eventOpt.get();
            ChannelDeliveryWorker worker = workers.get(attempt.getChannel());

            if (worker == null) {
                log.warn("Không tìm thấy worker hỗ trợ kênh: {}", attempt.getChannel());
                attempt.setStatus(DeliveryStatus.FAILED);
                attempt.setLastErrorCode("NO_WORKER_FOR_CHANNEL");
                deliveryRepository.save(attempt);
                continue;
            }

            try {
                worker.deliver(attempt, event);
                deliveryRepository.save(attempt);
            } catch (Exception e) {
                int nextAttempt = attempt.getAttemptCount() + 1;
                attempt.setAttemptCount(nextAttempt);
                attempt.setLastErrorCode(e.getClass().getSimpleName());
                attempt.setLastErrorMessage(retryPolicy.sanitizeErrorMessage(e));

                if (retryPolicy.canRetry(nextAttempt)) {
                    OffsetDateTime nextRetry = retryPolicy.calculateNextRetry(nextAttempt);
                    attempt.setStatus(DeliveryStatus.QUEUED);
                    attempt.setNextRetryAt(nextRetry);
                    log.warn("Lỗi phân phối kênh {} (Lần {}/{}). Đặt lịch thử lại lúc: {}. Lỗi: {}",
                            attempt.getChannel(), nextAttempt, RetryPolicy.MAX_ATTEMPTS, nextRetry, e.getMessage());
                } else {
                    attempt.setStatus(DeliveryStatus.FAILED);
                    attempt.setNextRetryAt(null);
                    log.error("Vượt quá số lần thử lại tối đa ({}). Đưa công việc sang Dead-Letter/FAILED. Event: {}, Kênh: {}",
                            RetryPolicy.MAX_ATTEMPTS, attempt.getEventId(), attempt.getChannel());
                }

                deliveryRepository.save(attempt);
            }
        }
    }

    /**
     * Recovery scheduler giải cứu các công việc bị kẹt ở trạng thái PROCESSING do service restart/crash
     */
    @Scheduled(fixedDelayString = "${notification.dispatcher.recovery-ms:120000}")
    @Transactional
    public void recoverStuckProcessingJobs() {
        OffsetDateTime threshold = OffsetDateTime.now().minusMinutes(5);
        List<DeliveryAttempt> stuckList = deliveryRepository.findStuckProcessingJobs(threshold, 20);

        if (stuckList.isEmpty()) {
            return;
        }

        log.warn("Phát hiện {} công việc bị kẹt PROCESSING quá 5 phút. Đang khôi phục...", stuckList.size());
        for (DeliveryAttempt attempt : stuckList) {
            int nextAttempt = attempt.getAttemptCount() + 1;
            attempt.setAttemptCount(nextAttempt);
            attempt.setLastErrorCode("STUCK_PROCESSING_RECOVERED");
            attempt.setLastErrorMessage("Công việc bị kẹt PROCESSING quá 5 phút do hệ thống khởi động lại.");

            if (retryPolicy.canRetry(nextAttempt)) {
                attempt.setStatus(DeliveryStatus.QUEUED);
                attempt.setNextRetryAt(OffsetDateTime.now().plusSeconds(15));
            } else {
                attempt.setStatus(DeliveryStatus.FAILED);
                attempt.setNextRetryAt(null);
            }
            deliveryRepository.save(attempt);
        }
    }
}
