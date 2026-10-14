package com.englishsmart.notification.repository;

import com.englishsmart.notification.entity.NotificationTemplate;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface NotificationTemplateRepository extends JpaRepository<NotificationTemplate, Long> {
    Optional<NotificationTemplate> findBySlug(String slug);

    List<NotificationTemplate> findByIsActiveTrue();
}
