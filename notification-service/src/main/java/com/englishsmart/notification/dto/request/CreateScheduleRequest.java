package com.englishsmart.notification.dto.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreateScheduleRequest {
    private Long creatorId;
    private String title;
    private String content;
    private String targetType; // ALL, CLASS, STUDENT, PERSONAL
    private String targetId; // ID lớp học hoặc ID học viên
    private String targetLabel; // Tên hiển thị: 'Lớp IELTS 6.5', 'Tất cả học viên'
    private OffsetDateTime scheduledAt; // Thời điểm kích hoạt
    private String remindType; // CLASS, EXAM, LESSON, GENERAL
    private String repeatType; // NONE, DAILY, WEEKLY
    private String channels; // IN_APP, EMAIL, ALL
}
