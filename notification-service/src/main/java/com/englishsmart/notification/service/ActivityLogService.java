package com.englishsmart.notification.service;

import com.englishsmart.notification.dto.request.LogActivityRequest;
import com.englishsmart.notification.dto.response.ActivityLogResponse;
import com.englishsmart.notification.entity.UserActivityLog;
import com.englishsmart.notification.repository.UserActivityLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class ActivityLogService {

    private final UserActivityLogRepository activityLogRepository;

    @Transactional
    public ActivityLogResponse logActivity(LogActivityRequest request) {
        UserActivityLog entity = UserActivityLog.builder()
                .userId(request.getUserId())
                .activityType(request.getActivityType() != null ? request.getActivityType().toUpperCase() : "GENERAL")
                .title(request.getTitle())
                .description(request.getDescription())
                .ipAddress(request.getIpAddress())
                .deviceInfo(request.getDeviceInfo())
                .status(request.getStatus() != null ? request.getStatus() : "SUCCESS")
                .metadata(request.getMetadata())
                .build();

        UserActivityLog saved = activityLogRepository.save(entity);
        log.info("Đã ghi nhật ký hoạt động: [{}] cho user: {}", saved.getActivityType(), saved.getUserId());
        return mapToResponse(saved);
    }

    @Transactional(readOnly = true)
    public Page<ActivityLogResponse> getUserActivities(Long userId, Pageable pageable) {
        return activityLogRepository.findByUserIdOrderByCreatedAtDesc(userId, pageable)
                .map(this::mapToResponse);
    }

    private ActivityLogResponse mapToResponse(UserActivityLog log) {
        return ActivityLogResponse.builder()
                .id(log.getId())
                .userId(log.getUserId())
                .activityType(log.getActivityType())
                .title(log.getTitle())
                .description(log.getDescription())
                .ipAddress(log.getIpAddress())
                .deviceInfo(log.getDeviceInfo())
                .status(log.getStatus())
                .metadata(log.getMetadata())
                .createdAt(log.getCreatedAt())
                .build();
    }
}
