package com.englishsmart.teacher.dto.response;

import com.englishsmart.teacher.enums.AssignmentType;
import lombok.*;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AssignmentResponse {
    private Long id;
    private Long classId;
    private Long teacherId;
    private AssignmentType assignmentType;
    private Long referenceId;
    private String referenceTitle;
    private String attachmentUrl;
    private String attachmentName;
    private String title;
    private String instructions;
    private OffsetDateTime dueDate;
    private BigDecimal passingScore;
    private Boolean isGraded;
    private Boolean allowRetake;
    private long submissionCount;
    private long gradedCount;

    // Bài nộp của chính học viên đang xem (null với giáo viên/admin hoặc khi chưa nộp)
    private AssignmentSubmissionResponse mySubmission;
}
