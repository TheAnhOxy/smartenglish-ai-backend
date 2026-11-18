package com.englishsmart.learning.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LearningPathMilestoneDTO {

    private String id;
    private Integer chapterNumber;
    private Integer weekNumber;
    private String titleVi;
    private String titleEn;
    private String descriptionVi;
    private String targetCefrLevel;
    private String status; // COMPLETED, IN_PROGRESS, LOCKED
    private Boolean isPremium;
    private String source; // SYSTEM, TEACHER
    private String ownership; // SYSTEM, TEACHER
    private Long createdBy;
    private Integer totalXpReward;
    private List<UnitDTO> units;
    private List<Map<String, Object>> modules;
    /** Khóa học bắt đầu theo kết quả kiểm tra đầu vào. */
    private Boolean placementStart;
    /** Khóa học thấp hơn trình độ đã kiểm tra: không bắt buộc, có thể học để ôn lại. */
    private Boolean belowPlacementLevel;
    /** Trình độ CEFR từ bài kiểm tra đầu vào gần nhất (null nếu chưa làm). */
    private String placementCefrLevel;
}

