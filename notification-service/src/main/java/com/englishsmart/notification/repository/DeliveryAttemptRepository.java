package com.englishsmart.notification.repository;

import com.englishsmart.notification.entity.DeliveryAttempt;
import com.englishsmart.notification.enums.DeliveryStatus;
import com.englishsmart.notification.enums.NotificationChannel;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface DeliveryAttemptRepository extends JpaRepository<DeliveryAttempt, Long> {
    List<DeliveryAttempt> findByEventId(String eventId);

    Optional<DeliveryAttempt> findByEventIdAndRecipientIdAndChannel(String eventId, Long recipientId, NotificationChannel channel);

    List<DeliveryAttempt> findByStatusAndNextRetryAtLessThanEqual(DeliveryStatus status, OffsetDateTime time);

    List<DeliveryAttempt> findByRecipientIdOrderByCreatedAtDesc(Long recipientId);

    /**
     * Quét các công việc QUEUED đến hạn xử lý với row-level locking (SKIP LOCKED) chống trùng lặp giữa các worker threads
     */
    @Query(value = "SELECT * FROM notification.delivery_attempts " +
            "WHERE status = 'QUEUED' " +
            "  AND (next_retry_at IS NULL OR next_retry_at <= :now) " +
            "ORDER BY id ASC " +
            "LIMIT :limit FOR UPDATE SKIP LOCKED", nativeQuery = true)
    List<DeliveryAttempt> findBatchForProcessing(@Param("now") OffsetDateTime now, @Param("limit") int limit);

    /**
     * Tìm các công việc bị kẹt ở trạng thái PROCESSING quá ngưỡng thời gian quy định để khôi phục
     */
    @Query(value = "SELECT * FROM notification.delivery_attempts " +
            "WHERE status = 'PROCESSING' " +
            "  AND updated_at <= :threshold " +
            "ORDER BY id ASC " +
            "LIMIT :limit FOR UPDATE SKIP LOCKED", nativeQuery = true)
    List<DeliveryAttempt> findStuckProcessingJobs(@Param("threshold") OffsetDateTime threshold, @Param("limit") int limit);
}
