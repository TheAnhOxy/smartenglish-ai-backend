package com.englishsmart.learning.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;

/** Trạng thái bài kiểm tra đầu vào của người dùng hiện tại. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PlacementStatusDTO {
    private boolean completed;
    private String cefrLevel;
    private Long attemptId;
    private OffsetDateTime completedAt;
    private String recommendedGoal;
}
