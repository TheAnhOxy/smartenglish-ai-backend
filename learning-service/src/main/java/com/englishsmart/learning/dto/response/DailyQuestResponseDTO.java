package com.englishsmart.learning.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DailyQuestResponseDTO {

    private Long id;
    private LocalDate challengeDate;
    private String theme;
    private String difficulty;
    private Integer totalXpReward;
    /** Gem thưởng thêm khi nhận thưởng nhiệm vụ ngày. */
    private Integer gemReward;
    /** Trình độ dùng để lập nhiệm vụ (null nếu chưa làm bài kiểm tra đầu vào). */
    private String cefrLevel;
    /** Thời gian ước tính để hoàn thành (phút). */
    private Integer estimatedMinutes;
    private List<Map<String, Object>> tasks;
    private Boolean isClaimed;
}
