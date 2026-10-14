package com.englishsmart.notification.repository;

import com.englishsmart.notification.entity.NotificationEvent;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface NotificationEventRepository extends JpaRepository<NotificationEvent, Long> {
    Optional<NotificationEvent> findByEventId(String eventId);

    boolean existsByEventId(String eventId);

    Page<NotificationEvent> findByRecipientIdOrderByCreatedAtDesc(Long recipientId, Pageable pageable);

    List<NotificationEvent> findByStatusAndScheduledAtLessThanEqual(String status, OffsetDateTime time);
}
