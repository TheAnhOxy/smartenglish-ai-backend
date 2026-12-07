package com.englishsmart.notification.service;

import com.englishsmart.notification.dto.request.CreateNotificationRequest;
import com.englishsmart.notification.dto.request.CreateScheduleRequest;
import com.englishsmart.notification.dto.response.ScheduledNotificationResponse;
import com.englishsmart.notification.entity.ScheduledNotification;
import com.englishsmart.notification.repository.ScheduledNotificationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class ScheduleNotificationService {

    private final ScheduledNotificationRepository scheduledRepository;
    private final NotificationService notificationService;

    @Transactional
    public ScheduledNotificationResponse createSchedule(CreateScheduleRequest request) {
        ScheduledNotification entity = ScheduledNotification.builder()
                .creatorId(request.getCreatorId())
                .title(request.getTitle())
                .content(request.getContent())
                .targetType(request.getTargetType() != null ? request.getTargetType() : "ALL")
                .targetId(request.getTargetId())
                .targetLabel(request.getTargetLabel())
                .scheduledAt(request.getScheduledAt() != null ? request.getScheduledAt() : OffsetDateTime.now().plusHours(1))
                .remindType(request.getRemindType() != null ? request.getRemindType() : "GENERAL")
                .repeatType(request.getRepeatType() != null ? request.getRepeatType() : "NONE")
                .status("PENDING")
                .channels(request.getChannels() != null ? request.getChannels() : "IN_APP")
                .build();

        ScheduledNotification saved = scheduledRepository.save(entity);
        log.info("Đã lên lịch thông báo ID: {} vào lúc: {}", saved.getId(), saved.getScheduledAt());
        return mapToResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<ScheduledNotificationResponse> getSchedules(Long creatorId, String status) {
        List<ScheduledNotification> list;
        if (status != null && !status.isBlank()) {
            list = scheduledRepository.findByCreatorIdAndStatusOrderByScheduledAtDesc(creatorId, status.toUpperCase());
        } else {
            list = scheduledRepository.findByCreatorIdOrderByScheduledAtDesc(creatorId);
        }
        return list.stream().map(this::mapToResponse).collect(Collectors.toList());
    }

    @Transactional
    public ScheduledNotificationResponse cancelSchedule(Long scheduleId, Long creatorId) {
        ScheduledNotification item = scheduledRepository.findById(scheduleId)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy lịch thông báo với ID: " + scheduleId));

        if (!item.getCreatorId().equals(creatorId)) {
            throw new RuntimeException("Bạn không có quyền hủy lịch thông báo này");
        }

        item.setStatus("CANCELLED");
        ScheduledNotification saved = scheduledRepository.save(item);
        log.info("Đã hủy lịch thông báo ID: {}", scheduleId);
        return mapToResponse(saved);
    }

    /**
     * Tự động quét các thông báo đến hạn mỗi 60 giây và kích hoạt gửi
     */
    @Scheduled(fixedRateString = "${notification.schedule.poll-ms:60000}")
    @Transactional
    public void processDueSchedules() {
        OffsetDateTime now = OffsetDateTime.now();
        List<ScheduledNotification> dueList = scheduledRepository.findDuePendingSchedules(now);

        if (dueList.isEmpty()) {
            return;
        }

        log.info("Đang xử lý {} lịch thông báo đến hạn...", dueList.size());
        for (ScheduledNotification item : dueList) {
            try {
                // Tạo thông báo gửi cho người tạo (hoặc học viên đích)
                Long targetUserId = item.getCreatorId();
                if ("STUDENT".equalsIgnoreCase(item.getTargetType()) && item.getTargetId() != null) {
                    try {
                        targetUserId = Long.parseLong(item.getTargetId());
                    } catch (NumberFormatException ignored) {}
                }

                String targetLabel = item.getTargetLabel() != null && !item.getTargetLabel().isBlank()
                        ? item.getTargetLabel()
                        : "Chỉ bản thân";
                String metaJson = "{\"targetLabel\":\"" + targetLabel.replace("\"", "\\\"") + "\"}";

                notificationService.createNotification(CreateNotificationRequest.builder()
                        .userId(targetUserId)
                        .title(item.getTitle())
                        .content(item.getContent())
                        .type("REMINDER")
                        .channel(item.getChannels())
                        .targetLink("/app/lop-hoc")
                        .senderId(item.getCreatorId())
                        .senderName("Nhắc nhở theo lịch")
                        .metadata(metaJson)
                        .build());

                item.setStatus("SENT");
                item.setSentAt(now);

                // Xử lý lặp lại nếu có
                if ("DAILY".equalsIgnoreCase(item.getRepeatType())) {
                    ScheduledNotification next = ScheduledNotification.builder()
                            .creatorId(item.getCreatorId())
                            .title(item.getTitle())
                            .content(item.getContent())
                            .targetType(item.getTargetType())
                            .targetId(item.getTargetId())
                            .targetLabel(item.getTargetLabel())
                            .scheduledAt(item.getScheduledAt().plusDays(1))
                            .remindType(item.getRemindType())
                            .repeatType(item.getRepeatType())
                            .status("PENDING")
                            .channels(item.getChannels())
                            .build();
                    scheduledRepository.save(next);
                } else if ("WEEKLY".equalsIgnoreCase(item.getRepeatType())) {
                    ScheduledNotification next = ScheduledNotification.builder()
                            .creatorId(item.getCreatorId())
                            .title(item.getTitle())
                            .content(item.getContent())
                            .targetType(item.getTargetType())
                            .targetId(item.getTargetId())
                            .targetLabel(item.getTargetLabel())
                            .scheduledAt(item.getScheduledAt().plusWeeks(1))
                            .remindType(item.getRemindType())
                            .repeatType(item.getRepeatType())
                            .status("PENDING")
                            .channels(item.getChannels())
                            .build();
                    scheduledRepository.save(next);
                }

                scheduledRepository.save(item);
                log.info("Đã gửi thành công lịch thông báo ID: {}", item.getId());
            } catch (Exception e) {
                log.error("Lỗi khi gửi lịch thông báo ID {}: {}", item.getId(), e.getMessage());
            }
        }
    }

    private ScheduledNotificationResponse mapToResponse(ScheduledNotification s) {
        return ScheduledNotificationResponse.builder()
                .id(s.getId())
                .creatorId(s.getCreatorId())
                .title(s.getTitle())
                .content(s.getContent())
                .targetType(s.getTargetType())
                .targetId(s.getTargetId())
                .targetLabel(s.getTargetLabel())
                .scheduledAt(s.getScheduledAt())
                .remindType(s.getRemindType())
                .repeatType(s.getRepeatType())
                .status(s.getStatus())
                .channels(s.getChannels())
                .sentAt(s.getSentAt())
                .createdAt(s.getCreatedAt())
                .build();
    }
}
