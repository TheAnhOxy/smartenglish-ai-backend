package com.englishsmart.notification.repository;

import com.englishsmart.notification.entity.NotificationUserSetting;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface NotificationUserSettingRepository extends JpaRepository<NotificationUserSetting, Long> {
    Optional<NotificationUserSetting> findByUserId(Long userId);
}
