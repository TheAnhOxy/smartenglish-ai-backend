package com.englishsmart.payment.repository;

import com.englishsmart.payment.entity.Subscription;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface SubscriptionRepository extends JpaRepository<Subscription, Long> {

    Optional<Subscription> findByUserId(Long userId);

    long countByStatus(com.englishsmart.payment.enums.SubscriptionStatus status);

    /** Thuê bao đã qua kỳ hạn nhưng còn ghi ACTIVE → chuyển sang CANCELLED (enum không có EXPIRED). */
    @org.springframework.data.jpa.repository.Modifying
    @org.springframework.data.jpa.repository.Query(
            "UPDATE Subscription s SET s.status = com.englishsmart.payment.enums.SubscriptionStatus.CANCELLED, " +
            "s.cancelReason = 'EXPIRED' " +
            "WHERE s.status = com.englishsmart.payment.enums.SubscriptionStatus.ACTIVE " +
            "AND s.currentPeriodEnd IS NOT NULL AND s.currentPeriodEnd < :now")
    int expireOverdue(@org.springframework.data.repository.query.Param("now") java.time.OffsetDateTime now);
}
