package com.englishsmart.payment.service.impl;

import com.englishsmart.payment.repository.SubscriptionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;

/** Mỗi 15 phút đóng các thuê bao đã quá kỳ hạn để trạng thái gói khớp với auth-service. */
@Slf4j
@Component
@RequiredArgsConstructor
public class SubscriptionExpiryScheduler {

    private final SubscriptionRepository subscriptionRepository;

    @Scheduled(initialDelay = 60_000, fixedDelay = 15 * 60_000)
    @Transactional
    public void expireOverdueSubscriptions() {
        int changed = subscriptionRepository.expireOverdue(OffsetDateTime.now());
        if (changed > 0) {
            log.info("Đã đóng {} thuê bao quá hạn", changed);
        }
    }
}
