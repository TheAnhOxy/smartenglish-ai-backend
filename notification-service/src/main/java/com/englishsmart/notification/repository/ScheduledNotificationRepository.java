package com.englishsmart.notification.repository;

import com.englishsmart.notification.entity.ScheduledNotification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.List;

@Repository
public interface ScheduledNotificationRepository extends JpaRepository<ScheduledNotification, Long> {

    List<ScheduledNotification> findByCreatorIdOrderByScheduledAtDesc(Long creatorId);

    List<ScheduledNotification> findByCreatorIdAndStatusOrderByScheduledAtDesc(Long creatorId, String status);

    @Query("SELECT s FROM ScheduledNotification s WHERE s.status = 'PENDING' AND s.scheduledAt <= :now ORDER BY s.scheduledAt ASC")
    List<ScheduledNotification> findDuePendingSchedules(@Param("now") OffsetDateTime now);
}
