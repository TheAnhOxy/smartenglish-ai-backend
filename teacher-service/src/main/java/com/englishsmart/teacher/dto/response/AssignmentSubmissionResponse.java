package com.englishsmart.teacher.dto.response;

import com.englishsmart.teacher.enums.SubmissionStatus;
import lombok.*;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AssignmentSubmissionResponse {
    private Long id;
    private Long assignmentId;
    private String assignmentTitle;
    private Long studentId;
    private String studentName;
    private String studentEmail;
    private Long referenceResultId;
    private SubmissionStatus status;
    private BigDecimal score;
    private OffsetDateTime submittedAt;
    private Boolean isLate;
    private String submissionText;
    private String attachmentUrl;
    private String attachmentName;
    private String feedbackText;
    private Long gradedBy;
    private OffsetDateTime gradedAt;
}
