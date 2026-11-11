package com.smartenglish.auth.service.impl;

import com.smartenglish.auth.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Caching;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Mỗi 15 phút hạ các tài khoản có gói trả phí đã hết hạn về gói Miễn phí. */
@Slf4j
@Component
@RequiredArgsConstructor
public class PlanExpiryScheduler {

    private final UserRepository userRepository;

    @Scheduled(initialDelay = 60_000, fixedDelay = 15 * 60_000)
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "users_detail", allEntries = true),
            @CacheEvict(value = "users_page", allEntries = true)
    })
    public void downgradeExpiredPlans() {
        int changed = userRepository.downgradeExpiredPlans();
        if (changed > 0) {
            log.info("Đã hạ {} tài khoản hết hạn gói về FREE", changed);
        }
    }
}
