package com.englishsmart.learning.dto.response;

import com.englishsmart.learning.enums.ExamAttemptStatus;
import lombok.*;

import java.time.OffsetDateTime;
import java.util.Map;
import java.util.Set;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ExamAttemptSessionResponseDTO {
    private Long attemptId;
    private Long examId;
    private Long userId;
    private ExamAttemptStatus status;
    private OffsetDateTime startedAt;
    private OffsetDateTime expiresAt;
    private Integer durationMinutes;
    private Integer timeSpentSeconds;
    private Map<String, String> answers;
    private Set<String> bookmarks;
    private Map<String, Object> examSnapshot;
}
